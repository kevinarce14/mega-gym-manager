package com.megagym.drink;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.DuplicateResourceException;
import com.megagym.common.exception.ResourceNotFoundException;

/** Lista de bebidas y sus ventas (sección 5.8 de CLAUDE.md). */
@Service
@Transactional(readOnly = true)
public class DrinkService {

    private final DrinkRepository drinkRepository;
    private final DrinkSaleRepository saleRepository;
    private final Clock clock;

    public DrinkService(DrinkRepository drinkRepository, DrinkSaleRepository saleRepository, Clock clock) {
        this.drinkRepository = drinkRepository;
        this.saleRepository = saleRepository;
        this.clock = clock;
    }

    // ----------------------------------------------------------------- lista

    public List<DrinkResponse> list() {
        return drinkRepository.findAllByOrderById().stream().map(DrinkResponse::from).toList();
    }

    @Transactional
    public DrinkResponse create(DrinkRequest request) {
        String name = availableName(request.name(), null);
        return DrinkResponse.from(drinkRepository.save(new Drink(name, normalize(request.price()))));
    }

    @Transactional
    public DrinkResponse update(Long id, DrinkRequest request) {
        Drink drink = findDrink(id);
        drink.update(availableName(request.name(), id), normalize(request.price()));
        return DrinkResponse.from(drink);
    }

    /** Se borra de verdad: las ventas guardan su propia copia del nombre y del monto. */
    @Transactional
    public void delete(Long id) {
        drinkRepository.delete(findDrink(id));
    }

    // ----------------------------------------------------------------- ventas

    @Transactional
    public DrinkSaleResponse sell(DrinkSaleRequest request) {
        LocalDate today = LocalDate.now(clock);
        LocalDate soldAt = request.soldAt() != null ? request.soldAt() : today;
        if (soldAt.isAfter(today)) {
            throw new BusinessRuleException("La fecha de la venta no puede ser futura.");
        }
        return DrinkSaleResponse.from(saleRepository.save(newSale(request, soldAt)));
    }

    @Transactional
    public DrinkSaleResponse voidSale(Long id, String reason) {
        DrinkSale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe una venta con id " + id + "."));
        sale.voidWith(reason);
        return DrinkSaleResponse.from(sale);
    }

    // ----------------------------------------------------------------- auxiliares

    private DrinkSale newSale(DrinkSaleRequest request, LocalDate soldAt) {
        // Exactamente uno de los dos: con ambos no se sabría cuál es el monto correcto.
        if ((request.drinkId() == null) == (request.amount() == null)) {
            throw new BusinessRuleException("Elegí una bebida de la lista o indicá el monto.");
        }
        if (request.drinkId() == null) {
            return new DrinkSale(DrinkSale.OTHER, 1, normalize(request.amount()), request.paymentMethod(), soldAt);
        }
        Drink drink = findDrink(request.drinkId());
        int quantity = request.quantity() != null ? request.quantity() : 1;
        return new DrinkSale(drink.getName(), quantity, drink.getPrice().multiply(BigDecimal.valueOf(quantity)),
                request.paymentMethod(), soldAt);
    }

    private Drink findDrink(Long id) {
        return drinkRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe una bebida con id " + id + "."));
    }

    /** El nombre sin espacios de más. Falla si ya lo tiene otra bebida o si es el reservado "Otra". */
    private String availableName(String requested, Long ownId) {
        String name = requested.trim();
        boolean taken = drinkRepository.findByNameIgnoreCase(name)
                .filter(drink -> !drink.getId().equals(ownId))
                .isPresent();
        if (taken || name.equalsIgnoreCase(DrinkSale.OTHER)) {
            throw new DuplicateResourceException("Ya hay una bebida con el nombre \"" + name + "\".");
        }
        return name;
    }

    /** @Digits ya garantiza que no haya más de 2 decimales: nunca redondea. */
    private static BigDecimal normalize(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
