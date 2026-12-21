package com.megagym.common;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Formato de montos para los mensajes al usuario: "$55.000" o "$55.000,50". */
public final class Money {

    private static final Locale ARGENTINA = Locale.forLanguageTag("es-AR");

    private Money() {
    }

    public static String format(BigDecimal amount) {
        boolean whole = amount.stripTrailingZeros().scale() <= 0;
        // Se crea uno por llamada porque DecimalFormat no es seguro entre hilos.
        DecimalFormat format = new DecimalFormat(whole ? "#,##0" : "#,##0.00",
                DecimalFormatSymbols.getInstance(ARGENTINA));
        return "$" + format.format(amount);
    }
}
