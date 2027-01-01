package com.megagym.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.megagym.TestcontainersConfiguration;
import com.megagym.security.JwtTokenService;

import jakarta.persistence.EntityManager;

/** Quién registró cada cosa, con tokens reales y la aplicación completa. Cada test se deshace al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class AuthorshipApiTest {

    private static final String MEMBER = """
            { "firstName": "Ana", "lastName": "Autoría", "dni": "46111222", "phone": "11 3060-1712"%s }
            """;

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService tokenService;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void createEmployee() {
        userRepository.save(new AppUser("juan", "hash", Role.EMPLOYEE));
    }

    /** Hace el pedido con la sesión de ese usuario y devuelve el JSON de la respuesta. */
    private String request(String username, HttpMethod method, String path, String body) throws Exception {
        String token = tokenService.issue(UsernamePasswordAuthenticationToken.authenticated(username, null,
                AuthorityUtils.NO_AUTHORITIES)).value();
        var request = mvc.method(method).uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        if (body != null) {
            request = request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        var response = request.exchange();
        assertThat(response).hasStatus2xxSuccessful();
        // Que el próximo pedido lea de la base y no de la memoria de esta transacción.
        entityManager.flush();
        entityManager.clear();
        return response.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    private String post(String username, String path, String body) throws Exception {
        return request(username, HttpMethod.POST, path, body);
    }

    private String get(String username, String path) throws Exception {
        return request(username, HttpMethod.GET, path, null);
    }

    @Test
    void cadaPagoGuardaAQuienLoCobro() throws Exception {
        int member = JsonPath.read(post("juan", "/api/members", MEMBER.formatted("")), "$.id");
        String fees = post("juan", "/api/members/" + member + "/fees",
                "{ \"paymentMethod\": \"CASH\", \"amount\": 20000 }");
        int fee = JsonPath.read(fees, "$[0].id");
        post("admin", "/api/fees/" + fee + "/payments", "{ \"paymentMethod\": \"CASH\", \"amount\": 1000 }");

        List<String> registeredBy = JsonPath.read(get("admin", "/api/members/" + member + "/fees"),
                "$[0].payments[*].registeredBy");
        assertThat(registeredBy).containsExactly("juan", "admin");

        // En la caja, el socio ocupa una sola fila con los dos que le cobraron.
        List<List<String>> payer = JsonPath.read(get("admin", "/api/reports/cash"),
                "$.payers[?(@.memberId == " + member + ")].registeredBy");
        assertThat(payer).containsExactly(List.of("juan", "admin"));
    }

    @Test
    void losDiasSueltosYLasBebidasTambien() throws Exception {
        int dayPass = JsonPath.read(post("juan", "/api/day-passes", "{ \"paymentMethod\": \"CASH\" }"), "$.id");
        int sale = JsonPath.read(
                post("juan", "/api/drink-sales", "{ \"paymentMethod\": \"CASH\", \"amount\": 1500 }"), "$.id");

        String cash = get("admin", "/api/reports/cash");
        List<String> passBy = JsonPath.read(cash, "$.dayPasses.items[?(@.id == " + dayPass + ")].registeredBy");
        List<String> saleBy = JsonPath.read(cash, "$.drinks.items[?(@.id == " + sale + ")].registeredBy");
        assertThat(passBy).containsExactly("juan");
        assertThat(saleBy).containsExactly("juan");

        // Anular no cambia quién lo cobró.
        String voided = post("admin", "/api/day-passes/" + dayPass + "/void", "{ \"reason\": \"Repetido\" }");
        assertThat(JsonPath.<String>read(voided, "$.registeredBy")).isEqualTo("juan");
    }

    @Test
    void editarUnSocioNoCambiaQuienLoRegistro() throws Exception {
        int member = JsonPath.read(post("juan", "/api/members", MEMBER.formatted("")), "$.id");

        request("admin", HttpMethod.PUT, "/api/members/" + member, MEMBER.formatted(", \"notes\": \"Viene de noche\""));

        String json = get("admin", "/api/members/" + member);
        assertThat(JsonPath.<String>read(json, "$.notes")).isEqualTo("Viene de noche");
        assertThat(JsonPath.<String>read(json, "$.registeredBy")).isEqualTo("juan");
    }

    @Test
    void noSePuedeRegistrarANombreDeOtro() throws Exception {
        String member = post("juan", "/api/members",
                MEMBER.formatted(", \"registeredBy\": \"admin\", \"createdBy\": 1"));

        assertThat(JsonPath.<String>read(member, "$.registeredBy")).isEqualTo("juan");
    }

    @Test
    void loAnteriorQuedaSinNombre() throws Exception {
        int member = JsonPath.read(post("juan", "/api/members", MEMBER.formatted("")), "$.id");
        entityManager.createNativeQuery("UPDATE members SET created_by = NULL WHERE id = " + member).executeUpdate();

        assertThat(JsonPath.<String>read(get("admin", "/api/members/" + member), "$.registeredBy")).isNull();
    }
}
