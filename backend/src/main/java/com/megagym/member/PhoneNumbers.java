package com.megagym.member;

import com.megagym.common.exception.BusinessRuleException;

/**
 * Normaliza teléfonos argentinos al formato que usa WhatsApp: 549 + código de área sin 0 + número sin 15.
 * Ejemplo: "11 3060-1712" -> "5491130601712".
 *
 * En Argentina, código de área + número siempre suman 10 dígitos (área de 2, 3 o 4 dígitos).
 */
public final class PhoneNumbers {

    /** Código de área que se asume si el número se escribe sin él (el gimnasio está en el GBA). */
    static final String DEFAULT_AREA_CODE = "11";

    private static final String WHATSAPP_PREFIX = "549";

    private PhoneNumbers() {
        // Clase de utilidades: no se instancia.
    }

    public static String normalize(String input) {
        if (input == null || input.isBlank()) {
            throw invalid(input);
        }
        String digits = input.replaceAll("\\D", ""); // deja solo los dígitos

        // Ya viene en formato internacional para WhatsApp
        if (digits.length() == 13 && digits.startsWith(WHATSAPP_PREFIX)) {
            return digits;
        }
        // +54 9 11 ... o +54 11 ...
        if (digits.startsWith("54") && digits.length() >= 12) {
            digits = digits.substring(2);
            if (digits.startsWith("9")) {
                digits = digits.substring(1);
            }
        }
        // 011 ... -> 11 ...
        if (digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        // Sin código de área: "3060-1712" (8 dígitos) o "15 3060-1712" (10 dígitos que empiezan con 15;
        // ningún código de área argentino empieza con 15). Los números de abonado nunca empiezan con 1
        // (reservado para servicios como 101 o 107): "11 3060-17" es un número incompleto, no uno local.
        if (digits.length() == 8 && !digits.startsWith("1")) {
            digits = DEFAULT_AREA_CODE + digits;
        } else if (digits.length() == 10 && digits.startsWith("15")) {
            digits = DEFAULT_AREA_CODE + digits.substring(2);
        }
        // Con el 15 en el medio: área + 15 + número = 12 dígitos
        if (digits.length() == 12) {
            digits = removeFifteen(digits);
        }
        if (digits.length() != 10) {
            throw invalid(input);
        }
        return WHATSAPP_PREFIX + digits;
    }

    /**
     * Quita el "15" que va después del código de área. El área puede tener 2, 3 o 4 dígitos:
     * el único código de 2 dígitos es 11; si no, se busca el 15 en la posición 3 y después en la 4.
     */
    private static String removeFifteen(String digits) {
        int[] candidates = digits.startsWith("11") ? new int[] {2} : new int[] {3, 4};
        for (int position : candidates) {
            if (digits.startsWith("15", position)) {
                return digits.substring(0, position) + digits.substring(position + 2);
            }
        }
        throw invalid(digits);
    }

    private static BusinessRuleException invalid(String input) {
        return new BusinessRuleException(
                "El teléfono \"" + (input == null ? "" : input) + "\" no es válido. "
                        + "Ingresalo con código de área, por ejemplo: 11 3060-1712.");
    }
}
