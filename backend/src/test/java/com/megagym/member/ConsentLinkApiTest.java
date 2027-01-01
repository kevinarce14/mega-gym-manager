package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.megagym.TestcontainersConfiguration;
import com.megagym.common.SecretToken;

/**
 * El enlace del QR con la aplicación completa. El dueño tiene sesión (@WithMockUser) y el socio no:
 * sus solicitudes van con anonymous().
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN")
class ConsentLinkApiTest {

    private static int nextDni = 45_000_000;

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private PhotoConsentRepository consentRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private Member member;
    private String dni;

    @BeforeEach
    void createMember() {
        dni = String.valueOf(nextDni++);
        member = new Member("Ana", "Gómez", "5491130601712", LocalDate.of(2026, 12, 1));
        member.setDni(dni);
        member = memberRepository.save(member);
    }

    private MvcTestResult createLink(boolean minor) {
        return mvc.post().uri("/api/members/" + member.getId() + "/consent-links")
                .contentType(MediaType.APPLICATION_JSON).content("{ \"minor\": " + minor + " }").exchange();
    }

    private String token(boolean minor) throws Exception {
        MvcTestResult result = createLink(minor);
        assertThat(result).hasStatus(201);
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    private MvcTestResult open(String token) {
        return mvc.get().uri("/api/public/consents/{token}", token).with(anonymous()).exchange();
    }

    private MvcTestResult answer(String token, String body) {
        return mvc.post().uri("/api/public/consents/{token}", token).with(anonymous())
                .contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private static String accept(String dni) {
        return "{ \"accepted\": true, \"noticeVersion\": 1, \"dni\": \"" + dni + "\" }";
    }

    private List<PhotoConsent> decisions() {
        return consentRepository.findByMemberIdOrderByIdDesc(member.getId());
    }

    @Test
    void elSocioLeeElAvisoYAceptaConSuDniUnaSolaVez() throws Exception {
        String token = token(false);

        MvcTestResult page = open(token);
        assertThat(page).hasStatusOk().bodyJson().extractingPath("$.firstName").isEqualTo("Ana");
        // Sin login no se muestra ningún otro dato del socio.
        assertThat(page).bodyText().doesNotContain("Gómez", dni, "5491130601712");
        assertThat(page).bodyText().contains("Responsable de Prueba", "Calle Falsa 123", "privacidad@example.com",
                // Texto obligatorio: Resolución AAIP 14/2018, art. 3.
                "LA AGENCIA DE ACCESO A LA INFORMACIÓN PÚBLICA, en su carácter de Órgano de Control de la Ley N° 25.326")
                .doesNotContain("{gimnasio}", "{responsable}", "{domicilio}", "{contacto}");

        assertThat(answer(token, accept(dni.substring(0, 2) + "." + dni.substring(2)))).hasStatus(204);

        assertThat(decisions()).singleElement().satisfies(consent -> {
            assertThat(consent.isAccepted()).isTrue();
            assertThat(consent.getMethod()).isEqualTo(ConsentMethod.DIGITAL);
            assertThat(consent.getNoticeText()).contains("Responsable de Prueba");
            assertThat(consent.getGuardianName()).isNull();
        });
        assertThat(open(token)).hasStatus(404);
        assertThat(answer(token, accept(dni))).hasStatus(404);
        assertThat(decisions()).hasSize(1);
    }

    @Test
    void alQuintoDniEquivocadoElCodigoDejaDeServir() throws Exception {
        String token = token(false);

        for (int i = 0; i < ConsentLink.MAX_FAILED_ATTEMPTS; i++) {
            assertThat(answer(token, accept("11222333"))).hasStatus(400).bodyJson()
                    .extractingPath("$.detail").asString().contains("no coincide");
        }

        assertThat(answer(token, accept(dni))).hasStatus(404);
        assertThat(decisions()).isEmpty();
    }

    @Test
    void puedeDecirQueNoSinPonerElDni() throws Exception {
        assertThat(answer(token(false), "{ \"accepted\": false, \"noticeVersion\": 1 }")).hasStatus(204);

        assertThat(decisions()).singleElement().returns(false, PhotoConsent::isAccepted);
    }

    @Test
    void porUnMenorAceptaUnAdultoConSuNombreYDni() throws Exception {
        String token = token(true);
        assertThat(open(token)).bodyJson().extractingPath("$.minor").isEqualTo(true);

        assertThat(answer(token, accept("20111222"))).hasStatus(400); // falta el nombre
        assertThat(answer(token, """
                { "accepted": true, "noticeVersion": 1, "dni": "%s", "guardianName": "Rosa Gómez" }
                """.formatted(dni))).hasStatus(400); // el DNI es el del chico
        assertThat(answer(token, """
                { "accepted": true, "noticeVersion": 1, "dni": "20111222", "guardianName": "Rosa Gómez" }
                """)).hasStatus(204);

        assertThat(decisions()).singleElement()
                .returns("Rosa Gómez", PhotoConsent::getGuardianName)
                .returns("20111222", PhotoConsent::getGuardianDni);
    }

    @Test
    void laFechaDeNacimientoYaIndicaQueEsMenor() {
        member.setBirthDate(LocalDate.now().minusYears(15));
        memberRepository.save(member);

        assertThat(createLink(false)).hasStatus(201).bodyJson().extractingPath("$.minor").isEqualTo(true);
    }

    @Test
    void vencidoOReemplazadoNoSirve() throws Exception {
        String first = token(false);
        String second = token(false);
        assertThat(open(first)).hasStatus(404);
        assertThat(open(second)).hasStatusOk();

        jdbc.update("update consent_links set expires_at = now() - interval '1 second' where member_id = ?",
                member.getId());
        assertThat(open(second)).hasStatus(404);
        assertThat(answer(second, accept(dni))).hasStatus(404);
    }

    @Test
    void elDuenoPuedeLeerElAviso() {
        assertThat(mvc.get().uri("/api/photo-notice")).hasStatusOk().bodyJson()
                .extractingPath("$.text").asString().contains("Responsable de Prueba");
        assertThat(mvc.get().uri("/api/photo-notice").with(anonymous())).hasStatus(401);
    }

    @Test
    void laBaseNoGuardaElCodigo() throws Exception {
        String token = token(false);

        String row = jdbc.queryForObject("select l::text from consent_links l where member_id = ?", String.class,
                member.getId());
        assertThat(row).doesNotContain(token).contains(SecretToken.hash(token));
    }

    @Test
    void dosRespuestasALaVezCuentanUnaSola() throws Exception {
        String token = token(false);
        Callable<Integer> accept = () -> answer(token, accept(dni)).getResponse().getStatus();

        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = executor.invokeAll(List.of(accept, accept));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(204, 404);
        }
        assertThat(decisions()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{ \"accepted\": true, \"noticeVersion\": 1 }",
            "{ \"accepted\": true, \"noticeVersion\": 1, \"dni\": \"12\" }"})
    void rechazaRespuestasIncompletasSinGastarElCodigo(String body) throws Exception {
        String token = token(false);

        assertThat(answer(token, body)).hasStatus(400);
        assertThat(answer(token, accept(dni).replace("1,", "99,"))).hasStatus(400); // leyó otra versión del aviso

        assertThat(open(token)).hasStatusOk();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
    void unCodigoInventadoNoSirve(String token) {
        assertThat(open(token)).hasStatus(404).bodyJson()
                .extractingPath("$.detail").isEqualTo("Este código venció o ya se usó. Pedí otro en el mostrador.");
    }

    @Test
    void soloElDuenoPuedeCrearElCodigoYHaceFaltaElDni() {
        assertThat(mvc.post().uri("/api/members/" + member.getId() + "/consent-links").with(anonymous())
                .contentType(MediaType.APPLICATION_JSON).content("{ \"minor\": false }")).hasStatus(401);

        member.setDni(null);
        memberRepository.save(member);
        assertThat(createLink(false)).hasStatus(400);
        assertThat(createLink(true)).hasStatus(201); // por un menor confirma el adulto, con su propio DNI
    }
}
