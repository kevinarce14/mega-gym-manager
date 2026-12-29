package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.megagym.TestcontainersConfiguration;
import com.megagym.fee.BillingProperties;
import com.megagym.fee.BillingRules;
import com.megagym.fee.FeeRepository;
import com.megagym.fee.LateFeeStart;
import com.megagym.fee.MemberBillingService;
import com.megagym.settings.SettingsRepository;
import com.megagym.settings.SettingsService;

/**
 * Búsqueda de socios contra PostgreSQL real: depende de unaccent(), que un mock no puede simular.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class MemberSearchTest {

    @Autowired
    private MemberRepository repository;

    @Autowired
    private MemberDeactivationRepository deactivationRepository;

    @Autowired
    private PhotoConsentRepository consentRepository;

    @Autowired
    private FeeRepository feeRepository;

    @Autowired
    private SettingsRepository settingsRepository;

    private MemberService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.systemDefaultZone();
        BillingRules rules = new BillingRules(new BillingProperties(LateFeeStart.PAYMENT_DATE));
        service = new MemberService(repository, deactivationRepository, consentRepository,
                new MemberBillingService(feeRepository, rules, new SettingsService(settingsRepository), clock), clock);

        save("Martín", "Muñoz", "30111222");
        save("Juan Carlos", "Pérez", "28999888");
        save("Ana", "García López", null);          // registro incompleto
        save("Lucía", "Álvarez", "41222333");
        save("Pedro", "Ñancul", "33666777");
        Member inactive = save("Martina", "Rodríguez", "35444555");
        inactive.deactivate();
        repository.flush();
    }

    private Member save(String firstName, String lastName, String dni) {
        Member member = new Member(firstName, lastName, "5491130601712", LocalDate.of(2026, 12, 1));
        member.setDni(dni);
        return repository.save(member);
    }

    private List<String> fullNames(String search, boolean incomplete) {
        return service.search(new MemberFilter(search, incomplete, null, false)).stream()
                .map(m -> m.firstName() + " " + m.lastName())
                .toList();
    }

    @Test
    void sinFiltrosDevuelveActivosOrdenadosPorApellidoComoEnEspanol() {
        // Á junto a la A (no al final) y Ñ entre la N y la O
        assertThat(fullNames(null, false)).containsExactly(
                "Lucía Álvarez", "Ana García López", "Martín Muñoz", "Pedro Ñancul", "Juan Carlos Pérez");
    }

    @ParameterizedTest
    @ValueSource(strings = {"martin", "MARTÍN", "munoz", "Muñoz", "  mart  "})
    void ignoraTildesYMayusculas(String search) {
        assertThat(fullNames(search, false)).containsExactly("Martín Muñoz");
    }

    @ParameterizedTest
    @ValueSource(strings = {"juan perez", "perez juan", "carlos", "JUAN CARLOS PÉREZ"})
    void aceptaVariasPalabrasEnCualquierOrden(String search) {
        assertThat(fullNames(search, false)).containsExactly("Juan Carlos Pérez");
    }

    @Test
    void encuentraApellidosCompuestos() {
        assertThat(fullNames("lopez", false)).containsExactly("Ana García López");
    }

    @ParameterizedTest
    @ValueSource(strings = {"30111", "30.111.222", "1222"})
    void buscaPorDniCompletoOParcial(String search) {
        assertThat(fullNames(search, false)).contains("Martín Muñoz");
    }

    @Test
    void noDevuelveSociosDadosDeBaja() {
        assertThat(fullNames("rodriguez", false)).isEmpty();
        // "mart" encuentra a Martín pero no a Martina, que está dada de baja
        assertThat(fullNames("mart", false)).containsExactly("Martín Muñoz");
    }

    @Test
    void filtraRegistrosIncompletos() {
        assertThat(fullNames(null, true)).containsExactly("Ana García López");
        assertThat(fullNames("martin", true)).isEmpty();
    }

    @Test
    void losComodinesDeLikeSeTomanComoTextoLiteral() {
        assertThat(fullNames("%", false)).isEmpty();
        assertThat(fullNames("_", false)).isEmpty();
    }

    @Test
    void sinCoincidenciasDevuelveListaVacia() {
        assertThat(fullNames("zzz", false)).isEmpty();
    }
}
