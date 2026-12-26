package com.megagym.settings;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;

@Service
@Transactional(readOnly = true)
public class SettingsService {

    private final SettingsRepository repository;

    public SettingsService(SettingsRepository repository) {
        this.repository = repository;
    }

    /** Configuración vigente, para los demás services. Se lee siempre de la base: un cambio rige al instante. */
    public Settings current() {
        return repository.findById(Settings.ID)
                .orElseThrow(() -> new IllegalStateException("Falta la fila de configuración (migración V8)."));
    }

    public SettingsData get() {
        return SettingsData.from(current());
    }

    @Transactional
    public SettingsData update(SettingsData data) {
        // Compara dos campos, así que no se puede validar con una anotación en cada uno.
        if (data.reminderOverdueUntilDays() < data.reminderOverdueAfterDays()) {
            throw new BusinessRuleException(
                    "El aviso de cuota vencida no puede dejar de sugerirse antes de empezar. Revisá los días.");
        }
        Settings settings = current();
        settings.update(data);
        return SettingsData.from(settings);
    }
}
