package com.megagym.settings;

/** Configuración de ejemplo para los tests, con mensajes cortos. */
public final class TestSettings {

    private TestSettings() {
    }

    public static SettingsData data() {
        return data(3, 2);
    }

    public static Settings settings() {
        return new Settings(data());
    }

    public static Settings settings(int dueSoonDays, int inactiveAfterMonths) {
        return new Settings(data(dueSoonDays, inactiveAfterMonths));
    }

    private static SettingsData data(int dueSoonDays, int inactiveAfterMonths) {
        return new SettingsData("MEGA GYM", dueSoonDays, inactiveAfterMonths, 3, 3, 10,
                "{nombre} vence {fecha}", "{nombre} hoy", "{nombre} venció", "{saldo}");
    }
}
