package com.megagym.demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** La demo online: arranca con los datos cargados y no permite lo que afectaría a otros visitantes. */
@SpringBootTest(properties = "megagym.demo.online=true")
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Import(DemoDataLoaderTest.DemoTestConfiguration.class)
@WithMockUser(username = "demo", roles = "ADMIN")
class DemoRestrictionsTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void noSePuedeCambiarLaContrasenia() {
        assertThat(mvc.put().uri("/api/auth/password").contentType(MediaType.APPLICATION_JSON).content("""
                { "currentPassword": "megagym-demo", "newPassword": "otra-clave-123" }
                """).exchange()).hasStatus(400).bodyJson()
                .extractingPath("$.detail").isEqualTo("En la demo no se puede cambiar la contraseña.");
    }

    @Test
    void lasFotosSeVenPeroNoSeCargan() {
        assertThat(mvc.get().uri("/api/members/1/photo").exchange()).hasStatusOk();
        assertThat(mvc.put().uri("/api/members/1/photo").multipart()
                .file(new MockMultipartFile("file", "foto.png", "image/png", new byte[] { 1 })).exchange())
                .hasStatus(400).bodyJson()
                .extractingPath("$.detail").isEqualTo("En la demo no se pueden cargar fotos.");
    }

    @Test
    void elRestoFunciona() {
        assertThat(mvc.post().uri("/api/members/1/fees").contentType(MediaType.APPLICATION_JSON)
                .content("{ \"paymentMethod\": \"CASH\" }").exchange()).hasStatus(201);
    }
}
