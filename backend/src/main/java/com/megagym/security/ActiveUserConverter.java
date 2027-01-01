package com.megagym.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

/**
 * Convierte un JWT válido en el usuario de la request. Es como el validate() de una JwtStrategy de Passport.
 *
 * El token dice quién es, pero si puede entrar y con qué rol se lee de la base EN CADA REQUEST. Un JWT no se
 * puede anular: si se confiara en lo que dice, a quien le quitan el acceso le seguiría andando hasta que
 * venza (15 horas). El costo es una consulta chica por request.
 */
class ActiveUserConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserDetailsService userDetailsService;

    ActiveUserConverter(UserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(jwt.getSubject());
        } catch (UsernameNotFoundException e) {
            throw new InvalidBearerTokenException("El usuario del token ya no existe.", e);
        }
        if (!user.isEnabled()) {
            throw new InvalidBearerTokenException("El usuario del token ya no tiene acceso.");
        }
        // El "principal" es el usuario completo: de ahí sale el id para guardar quién registró cada cosa.
        return UsernamePasswordAuthenticationToken.authenticated(user, jwt, user.getAuthorities());
    }
}
