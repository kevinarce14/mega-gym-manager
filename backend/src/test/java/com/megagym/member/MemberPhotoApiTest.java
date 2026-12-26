package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.megagym.TestcontainersConfiguration;

/** Fotos con la aplicación completa: los bytes van a PostgreSQL y vuelven iguales. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser
class MemberPhotoApiTest {

    private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 1, 2 };
    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 7 };

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MemberRepository memberRepository;

    private String memberUri;
    private String photoUri;

    @BeforeEach
    void createMember() {
        // Directo por el repositorio: los tests sin sesión no podrían crearlo por la API.
        Member member = new Member("Ana", "Gómez", "5491130601712", LocalDate.of(2026, 12, 1));
        member.setPhotoConsent(true);
        memberUri = "/api/members/" + memberRepository.save(member).getId();
        photoUri = memberUri + "/photo";
    }

    private MvcTestResult upload(byte[] content) {
        // El Content-Type declarado es falso a propósito: el backend tiene que mirar los bytes.
        return mvc.perform(multipart(HttpMethod.PUT, photoUri)
                .file(new MockMultipartFile("file", "foto.gif", "image/gif", content)));
    }

    private MvcTestResult getPhoto() {
        return mvc.get().uri(photoUri).exchange();
    }

    private Object hasPhoto() throws Exception {
        return JsonPath.read(mvc.get().uri(memberUri).exchange().getResponse().getContentAsString(), "$.hasPhoto");
    }

    @Test
    void cargarVerReemplazarYBorrar() throws Exception {
        assertThat(getPhoto()).hasStatus(404);

        assertThat(upload(JPEG)).hasStatus(204);
        assertThat(hasPhoto()).isEqualTo(true);
        assertThat(getPhoto()).hasStatusOk().hasContentType(MediaType.IMAGE_JPEG)
                .hasHeader(HttpHeaders.CACHE_CONTROL, "no-cache, private")
                .body().isEqualTo(JPEG);

        assertThat(upload(PNG)).hasStatus(204);
        assertThat(getPhoto()).hasStatusOk().hasContentType(MediaType.IMAGE_PNG).body().isEqualTo(PNG);

        assertThat(mvc.delete().uri(photoUri)).hasStatus(204);
        assertThat(mvc.delete().uri(photoUri)).hasStatus(204); // borrar dos veces no da error
        assertThat(hasPhoto()).isEqualTo(false);
        assertThat(getPhoto()).hasStatus(404);
    }

    @Test
    void siNoCambioRespondeSinLaImagen() {
        upload(JPEG);
        String etag = getPhoto().getResponse().getHeader(HttpHeaders.ETAG);
        assertThat(etag).isNotBlank();

        assertThat(mvc.get().uri(photoUri).header(HttpHeaders.IF_NONE_MATCH, etag))
                .hasStatus(304).body().isEmpty();
        assertThat(mvc.get().uri(photoUri).header(HttpHeaders.IF_NONE_MATCH, "\"otra\"")).hasStatusOk();
    }

    @Test
    void siElSocioRetiraSuConsentimientoSeBorraLaFoto() throws Exception {
        upload(JPEG);

        assertThat(mvc.put().uri(memberUri).contentType(MediaType.APPLICATION_JSON).content("""
                { "firstName": "Ana", "lastName": "Gómez", "phone": "11 3060-1712", "photoConsent": false }
                """)).hasStatusOk();

        assertThat(hasPhoto()).isEqualTo(false);
        assertThat(getPhoto()).hasStatus(404);
    }

    @Test
    void editarElSocioConservaLaFoto() throws Exception {
        upload(JPEG);

        mvc.put().uri(memberUri).contentType(MediaType.APPLICATION_JSON).content("""
                { "firstName": "Ana María", "lastName": "Gómez", "phone": "11 3060-1712", "photoConsent": true }
                """).exchange();

        assertThat(hasPhoto()).isEqualTo(true);
        assertThat(getPhoto()).hasStatusOk();
    }

    @Test
    void losErroresTienenSuCodigo() {
        assertThat(upload("hola".getBytes())).hasStatus(400).bodyJson()
                .extractingPath("$.detail").isEqualTo("La foto tiene que ser una imagen JPEG, PNG o WebP.");
        assertThat(mvc.perform(multipart(HttpMethod.PUT, photoUri))).hasStatus(400).bodyJson()
                .extractingPath("$.detail").isEqualTo("Falta el archivo \"file\" en la solicitud.");

        photoUri = "/api/members/999999/photo";
        assertThat(upload(JPEG)).hasStatus(404);
        assertThat(mvc.delete().uri(photoUri)).hasStatus(404);
    }

    @Test
    @WithAnonymousUser
    void sinSesionNoSeAccede() {
        assertThat(getPhoto()).hasStatus(401);
        assertThat(upload(JPEG)).hasStatus(401);
    }
}
