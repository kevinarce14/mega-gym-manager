package com.megagym.member;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.settings.SettingsService;

/** Aviso que lee el socio antes de aceptar. Cada versión es un archivo que ya no se cambia: photo-notice/v1.txt. */
@Component
public class PhotoNotice {

    private final SettingsService settingsService;
    private final PrivacyProperties privacy;
    private final String template = read(PhotoConsent.NOTICE_VERSION);

    public PhotoNotice(SettingsService settingsService, PrivacyProperties privacy) {
        this.settingsService = settingsService;
        this.privacy = privacy;
    }

    /** El texto vigente, con los datos del gimnasio. Los párrafos están separados por una línea vacía. */
    public String text() {
        if (!privacy.isComplete()) {
            throw new BusinessRuleException("Faltan los datos del responsable para armar el aviso de privacidad "
                    + "(PRIVACY_OWNER_NAME, PRIVACY_ADDRESS y PRIVACY_CONTACT).");
        }
        return template
                .replace("{gimnasio}", settingsService.current().getGymName())
                .replace("{responsable}", privacy.ownerName().strip())
                .replace("{domicilio}", privacy.address().strip())
                .replace("{contacto}", privacy.contact().strip());
    }

    private static String read(int version) {
        try {
            return new ClassPathResource("photo-notice/v" + version + ".txt")
                    .getContentAsString(StandardCharsets.UTF_8).replace("\r\n", "\n").strip();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el aviso de privacidad v" + version, e);
        }
    }
}
