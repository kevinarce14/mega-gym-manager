package com.megagym.member;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Quién responde por los datos de los socios: bloque "megagym.privacy" de application.yml. La ley pide
 * informarlo (Ley 25.326, art. 6). Son datos del dueño: van en variables de entorno y no en el repositorio.
 *
 * @param ownerName nombre completo o razón social del responsable
 * @param address   su domicilio
 * @param contact   dónde escribirle para ver, corregir o borrar los datos (email o teléfono)
 */
@ConfigurationProperties("megagym.privacy")
public record PrivacyProperties(String ownerName, String address, String contact) {

    boolean isComplete() {
        return isPresent(ownerName) && isPresent(address) && isPresent(contact);
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
