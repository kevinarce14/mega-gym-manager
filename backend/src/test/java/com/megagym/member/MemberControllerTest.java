package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.megagym.security.SecurityConfig;
import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.DuplicateResourceException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.fee.MemberBilling;
import com.megagym.fee.MemberStatus;

/**
 * Test de la capa web: levanta el controller y el GlobalExceptionHandler (sin base de datos).
 * Verifica rutas, códigos HTTP, validaciones y el formato de los errores.
 */
@WebMvcTest(MemberController.class)
@Import(SecurityConfig.class) // @WebMvcTest no carga las @Configuration: sin esto aplica la seguridad por defecto de Spring Boot
@WithMockUser(roles = "ADMIN") // las requests llegan como un usuario logueado (sin pasar por el JWT)
class MemberControllerTest {

    @Autowired
    private MockMvcTester mvc;

    /** Lo pide SecurityConfig para revisar que el usuario del token siga activo. */
    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private MemberService memberService;

    private static final MemberBilling UP_TO_DATE = new MemberBilling(
            MemberStatus.UP_TO_DATE, "Al día", LocalDate.of(2027, 1, 20), BigDecimal.ZERO);

    private static final String VALID_BODY = """
            { "firstName": "Juan", "lastName": "Pérez", "phone": "11 3060-1712", "dni": "30111222" }
            """;

    private static MemberResponse response(long id) {
        return new MemberResponse(id, "Juan", "Pérez", "5491130601712", null, null, null, null,
                false, null, LocalDate.of(2026, 12, 20), true, true, UP_TO_DATE, "admin", Instant.now(), Instant.now());
    }

    @Test
    void crearDevuelve201ConLocation() {
        when(memberService.create(any())).thenReturn(response(7));

        assertThat(mvc.post().uri("/api/members").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .hasStatus(201)
                .hasHeader("Location", "http://localhost/api/members/7")
                .bodyJson()
                .extractingPath("$.phone").isEqualTo("5491130601712");
    }

    @Test
    void crearSinCamposObligatoriosDevuelve400ConErroresPorCampo() {
        String body = """
                { "firstName": "", "email": "no-es-un-email" }
                """;

        var result = mvc.post().uri("/api/members").contentType(MediaType.APPLICATION_JSON).content(body);

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Datos inválidos");
        assertThat(result).bodyJson().extractingPath("$.errors.firstName").isEqualTo("El nombre es obligatorio");
        assertThat(result).bodyJson().extractingPath("$.errors.lastName").isEqualTo("El apellido es obligatorio");
        assertThat(result).bodyJson().extractingPath("$.errors.phone").isEqualTo("El teléfono es obligatorio");
        assertThat(result).bodyJson().extractingPath("$.errors.dni").isEqualTo("El DNI es obligatorio");
        assertThat(result).bodyJson().extractingPath("$.errors.email").isEqualTo("El email no tiene un formato válido");
        verifyNoInteractions(memberService); // con datos inválidos, el service ni se llama
    }

    @Test
    void editarNoExigeElDni() { // para los socios cargados antes de que fuera obligatorio
        when(memberService.update(any(), any())).thenReturn(response(7));

        assertThat(mvc.put().uri("/api/members/7").contentType(MediaType.APPLICATION_JSON).content("""
                { "firstName": "Juan", "lastName": "Pérez", "phone": "11 3060-1712" }
                """)).hasStatusOk();
    }

    @Test
    void crearConFechaMalFormateadaDevuelve400() {
        String body = """
                { "firstName": "Juan", "lastName": "Pérez", "phone": "11 3060-1712", "birthDate": "03/05/1990" }
                """;

        assertThat(mvc.post().uri("/api/members").contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatus(400)
                .bodyJson()
                .extractingPath("$.title").isEqualTo("Formato inválido");
    }

    @Test
    void crearConDniDuplicadoDevuelve409() {
        when(memberService.create(any())).thenThrow(new DuplicateResourceException("Ya existe un socio con el DNI 30111222."));

        assertThat(mvc.post().uri("/api/members").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .hasStatus(409)
                .bodyJson()
                .extractingPath("$.detail").isEqualTo("Ya existe un socio con el DNI 30111222.");
    }

    @Test
    void crearConTelefonoInvalidoDevuelve400() {
        when(memberService.create(any())).thenThrow(new BusinessRuleException("El teléfono \"123\" no es válido."));

        assertThat(mvc.post().uri("/api/members").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .hasStatus(400)
                .bodyJson()
                .extractingPath("$.title").isEqualTo("Dato inválido");
    }

    @Test
    void listarPasaLosFiltrosAlService() {
        when(memberService.search(new MemberFilter("martin", true, null, false))).thenReturn(java.util.List.of(
                new MemberSummary(1L, "Martín", "Muñoz", "5491130601712", null, false, true, UP_TO_DATE)));

        assertThat(mvc.get().uri("/api/members").param("search", "martin").param("incomplete", "true"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[0].lastName").isEqualTo("Muñoz");
    }

    @Test
    void listarSinParametrosUsaValoresPorDefecto() {
        when(memberService.search(new MemberFilter(null, false, null, false))).thenReturn(java.util.List.of());

        assertThat(mvc.get().uri("/api/members")).hasStatusOk().bodyJson().isEqualTo("[]");
        verify(memberService).search(new MemberFilter(null, false, null, false));
    }

    @Test
    void filtraPorEstadoYDeuda() {
        when(memberService.search(new MemberFilter(null, false, MemberStatus.OVERDUE, true))).thenReturn(java.util.List.of(
                new MemberSummary(1L, "Martín", "Muñoz", "5491130601712", null, false, true, new MemberBilling(
                        MemberStatus.OVERDUE, "Vencido", LocalDate.of(2026, 12, 1), new BigDecimal("35000.00")))));

        var result = mvc.get().uri("/api/members").param("status", "OVERDUE").param("withDebt", "true").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$[0].billing.statusLabel").isEqualTo("Vencido");
        assertThat(result).bodyJson().extractingPath("$[0].billing.balance").isEqualTo(35000.00);
    }

    @Test
    void unEstadoInexistenteDevuelve400() {
        assertThat(mvc.get().uri("/api/members").param("status", "MOROSO")).hasStatus(400);
    }

    @Test
    void verSocioInexistenteDevuelve404() {
        when(memberService.get(99L)).thenThrow(new ResourceNotFoundException("No existe un socio activo con id 99."));

        assertThat(mvc.get().uri("/api/members/99"))
                .hasStatus(404)
                .bodyJson()
                .extractingPath("$.detail").isEqualTo("No existe un socio activo con id 99.");
    }

    @Test
    void idNoNumericoDevuelve400() {
        assertThat(mvc.get().uri("/api/members/abc"))
                .hasStatus(400)
                .bodyJson()
                .extractingPath("$.title").isEqualTo("Parámetro inválido");
    }

    @Test
    void editarDevuelve200() {
        when(memberService.update(eq(7L), any())).thenReturn(response(7));

        assertThat(mvc.put().uri("/api/members/7").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.id").isEqualTo(7);
    }

    @Test
    void bajaDevuelve204() {
        assertThat(mvc.delete().uri("/api/members/7")).hasStatus(204);
        verify(memberService).deactivate(7L);
    }

    @Test
    void bajaDeSocioInexistenteDevuelve404() {
        doThrow(new ResourceNotFoundException("No existe un socio activo con id 99."))
                .when(memberService).deactivate(99L);

        assertThat(mvc.delete().uri("/api/members/99")).hasStatus(404);
    }

    @Test
    void errorInesperadoDevuelve500SinDetallesInternos() {
        when(memberService.get(1L)).thenThrow(new IllegalStateException("NullPointer en la línea 42"));

        var result = mvc.get().uri("/api/members/1");

        assertThat(result).hasStatus(500);
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("Ocurrió un error inesperado. Intentá de nuevo en unos minutos.");
    }
}
