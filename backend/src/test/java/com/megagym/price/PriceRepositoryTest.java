package com.megagym.price;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.megagym.TestcontainersConfiguration;

/**
 * Contra PostgreSQL real: verifica la migración V3 (incluidos los precios iniciales)
 * y la consulta del precio vigente.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PriceRepositoryTest {

    private static final LocalDate DEC_20 = LocalDate.of(2026, 12, 20);

    @Autowired
    private PriceRepository repository;

    private BigDecimal currentAmount(PaymentMethod method, LocalDate date) {
        return repository.findFirstByPaymentMethodAndValidFromLessThanEqualOrderByValidFromDescIdDesc(method, date)
                .orElseThrow()
                .getAmount();
    }

    @Test
    void laMigracionCargaLosPreciosDeDiciembre2026() {
        assertThat(currentAmount(PaymentMethod.CASH, DEC_20)).isEqualByComparingTo("55000");
        assertThat(currentAmount(PaymentMethod.TRANSFER, DEC_20)).isEqualByComparingTo("60000");
        assertThat(currentAmount(PaymentMethod.MERCADO_PAGO, DEC_20)).isEqualByComparingTo("60000");
    }

    @Test
    void unPrecioAFuturoNoRigeHastaSuFecha() {
        repository.saveAndFlush(new Price(PaymentMethod.CASH, new BigDecimal("58000.00"), LocalDate.of(2027, 1, 1)));

        assertThat(currentAmount(PaymentMethod.CASH, LocalDate.of(2026, 12, 31))).isEqualByComparingTo("55000");
        assertThat(currentAmount(PaymentMethod.CASH, LocalDate.of(2027, 1, 1))).isEqualByComparingTo("58000");
    }

    @Test
    void dosPreciosElMismoDiaGanaElUltimoCargado() {
        repository.saveAndFlush(new Price(PaymentMethod.TRANSFER, new BigDecimal("62000.00"), DEC_20));
        repository.saveAndFlush(new Price(PaymentMethod.TRANSFER, new BigDecimal("61000.00"), DEC_20));

        assertThat(currentAmount(PaymentMethod.TRANSFER, DEC_20)).isEqualByComparingTo("61000");
    }

    @Test
    void antesDelPrimerPrecioNoHayPrecioVigente() {
        assertThat(repository.findFirstByPaymentMethodAndValidFromLessThanEqualOrderByValidFromDescIdDesc(
                PaymentMethod.CASH, LocalDate.of(2026, 11, 30))).isEmpty();
    }

    @Test
    void historyOrdenaDelMasNuevoAlMasViejo() {
        repository.saveAndFlush(new Price(PaymentMethod.CASH, new BigDecimal("58000.00"), LocalDate.of(2027, 1, 1)));

        assertThat(repository.findAllByOrderByValidFromDescIdDesc())
                .hasSize(4)
                .first().extracting(Price::getValidFrom).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    void laBaseRechazaMontosNoPositivos() {
        assertThatThrownBy(() -> repository.saveAndFlush(
                new Price(PaymentMethod.CASH, BigDecimal.ZERO, DEC_20)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
