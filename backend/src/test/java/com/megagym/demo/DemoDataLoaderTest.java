package com.megagym.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.megagym.config.TimeConfig;
import com.megagym.dashboard.DashboardResponse.MemberCounts;
import com.megagym.dashboard.DashboardService;
import com.megagym.member.MemberRepository;
import com.megagym.report.CashReport;
import com.megagym.report.ReportService;

/** La demo completa sobre una base real, "viajando" a fechas difíciles con un reloj que se puede mover. */
@SpringBootTest(properties = "megagym.demo.phone=")
@ActiveProfiles("demo")
@Import(DemoDataLoaderTest.DemoTestConfiguration.class)
class DemoDataLoaderTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class DemoTestConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgresContainer() {
            return new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"))
                    .withDatabaseName("megagym_demo");
        }

        @Bean
        @Primary
        MovableClock movableClock() {
            return new MovableClock();
        }
    }

    static class MovableClock extends Clock {

        private Instant now = Instant.now();

        void setDate(LocalDate date) {
            now = date.atTime(LocalTime.NOON).atZone(TimeConfig.ZONE).toInstant();
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return TimeConfig.ZONE;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }
    }

    @Autowired
    private DemoDataLoader loader;
    @Autowired
    private MovableClock clock;
    @Autowired
    private Flyway flyway;
    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private ReportService reportService;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private void reloadOn(LocalDate date) {
        clock.setDate(date);
        flyway.clean();
        flyway.migrate();
        loader.load();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "2027-01-01", "2027-01-31", "2027-02-28", "2027-03-31", "2028-02-29", "2028-03-30" })
    void muestraLosMismosCasosCualquierDia(LocalDate today) {
        reloadOn(today);

        assertThat(memberRepository.count()).isEqualTo(50);
        assertThat(dashboardService.get().members())
                .isEqualTo(new MemberCounts(24, 7, 11, 4, 7, 5));
        // Para avisar hoy: 7 por vencer y 3 vencidos. A Julieta, vencida hace 5 días, ya se le avisó ayer.
        assertThat(dashboardService.get().reminders()).hasSize(10);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payments WHERE paid_at > ?", Long.class, today)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payments WHERE voided", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM day_passes WHERE paid_at <= ?", Long.class, today)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM drink_sales WHERE sold_at <= ?", Long.class, today)).isEqualTo(30);
        CashReport cash = reportService.cash(YearMonth.from(today));
        assertThat(cash.total()).isPositive();
        assertThat(cash.payers().stream().map(CashReport.Payer::total).reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(cash.dayPasses().total())
                .add(cash.drinks().total()))
                .isEqualByComparingTo(cash.total());
    }

    @Test
    void siYaHayDatosNoLosToca() {
        reloadOn(LocalDate.of(2026, 12, 27));
        jdbc.update("UPDATE members SET last_name = 'Editado' WHERE id = 1");

        loader.load();

        assertThat(memberRepository.count()).isEqualTo(50);
        assertThat(jdbc.queryForObject("SELECT last_name FROM members WHERE id = 1", String.class))
                .isEqualTo("Editado");
    }

    @Test
    void seNiegaAUsarUnaBaseQueNoSeaLaDeDemo(@Autowired PostgreSQLContainer postgres) {
        String url = postgres.getJdbcUrl().replace("/megagym_demo", "/postgres");
        var other = new SingleConnectionDataSource(url, postgres.getUsername(), postgres.getPassword(), true);

        assertThatThrownBy(() -> DemoDatabase.requireDemo(other))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("está conectado a \"postgres\"");
        other.destroy();
    }
}
