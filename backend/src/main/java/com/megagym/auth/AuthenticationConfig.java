package com.megagym.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * El AuthenticationManager verifica usuario y contraseña en el login.
 *
 * Piezas de Spring Security:
 * - AuthenticationManager: la "puerta" a la que se le pregunta "¿estas credenciales son válidas?".
 * - DaoAuthenticationProvider: la implementación para usuario + contraseña. Busca el usuario con
 *   el UserDetailsService (nuestra tabla users), compara la contraseña con el hash BCrypt y revisa
 *   que esté habilitado. Si algo falla, lanza una AuthenticationException.
 *
 * Detalle de seguridad: si el usuario no existe, igual calcula un hash BCrypt de mentira. Así la
 * respuesta tarda lo mismo y no se puede averiguar qué usuarios existen midiendo tiempos.
 *
 * Está separado de SecurityConfig para que los @WebMvcTest (que importan SecurityConfig) no
 * necesiten la base de datos.
 */
@Configuration
public class AuthenticationConfig {

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {
        var provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}
