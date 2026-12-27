package com.megagym.demo;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.megagym.common.exception.BusinessRuleException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lo que no se puede hacer en la demo online, donde cualquiera entra con el mismo usuario: cambiar la
 * contraseña (dejaría afuera al resto) y subir fotos (las verían los demás visitantes).
 *
 * Un HandlerInterceptor se ejecuta antes del controller, como un guard de NestJS. Así las reglas de la
 * demo quedan acá y los controllers no se enteran de que existe.
 */
@Configuration
@Profile("demo")
@ConditionalOnProperty("megagym.demo.online") // solo si vale true
class DemoRestrictions implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(blockPut("En la demo no se puede cambiar la contraseña."))
                .addPathPatterns("/api/auth/password");
        registry.addInterceptor(blockPut("En la demo no se pueden cargar fotos."))
                .addPathPatterns("/api/members/*/photo");
    }

    private static HandlerInterceptor blockPut(String message) {
        return new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if ("PUT".equals(request.getMethod())) {
                    throw new BusinessRuleException(message);
                }
                return true;
            }
        };
    }
}
