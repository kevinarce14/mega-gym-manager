package com.megagym.demo;

import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.megagym.user.AdminInitializer;

/**
 * Carga la demo antes de que el servidor empiece a recibir solicitudes.
 *
 * Un ApplicationRunner corre cuando el servidor ya está abierto: el primer visitante podría encontrar la
 * app vacía. SmartLifecycle permite elegir el orden de arranque: Spring inicia los componentes de menor
 * a mayor "phase", y el servidor web es de los últimos.
 */
@Component
@Profile("demo")
class DemoStartup implements SmartLifecycle {

    private final AdminInitializer adminInitializer;
    private final DemoDataLoader loader;
    private boolean running;

    DemoStartup(AdminInitializer adminInitializer, DemoDataLoader loader) {
        this.adminInitializer = adminInitializer;
        this.loader = loader;
    }

    @Override
    public void start() {
        adminInitializer.run(null); // vuelve a correr después, pero si el usuario ya existe no hace nada
        loader.load();
        running = true;
    }

    @Override
    public void stop() {
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return 0;
    }
}
