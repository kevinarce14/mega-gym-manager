package com.megagym.reminder;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;

/** Envío manual: un enlace wa.me abre WhatsApp con el mensaje escrito y el dueño toca "Enviar". */
@Component
public class WhatsAppLinkSender implements ReminderSender {

    @Override
    public Optional<String> linkFor(String phone, String message) {
        return Optional.of("https://wa.me/" + phone + "?text=" + UriUtils.encode(message, StandardCharsets.UTF_8));
    }

    @Override
    public void send(String phone, String message) {
        // Nada que hacer: lo envía el dueño desde su WhatsApp.
    }
}
