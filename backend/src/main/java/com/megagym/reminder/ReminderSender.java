package com.megagym.reminder;

import java.util.Optional;

/**
 * Forma de enviar un recordatorio. ReminderService depende de esta interfaz y no de una implementación:
 * para pasar al envío automático alcanza con agregar un WhatsAppCloudApiSender.
 */
public interface ReminderSender {

    /** Enlace que tiene que abrir el dueño para enviarlo. Vacío si lo envía el servidor. */
    Optional<String> linkFor(String phone, String message);

    /** Envía el mensaje, si lo hace el servidor. Si falla, lanza una excepción y no se registra. */
    void send(String phone, String message);
}
