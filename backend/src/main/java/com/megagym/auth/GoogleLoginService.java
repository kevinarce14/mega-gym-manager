package com.megagym.auth;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Service;

import com.megagym.security.JwtTokenService;
import com.megagym.security.JwtTokenService.IssuedToken;
import com.megagym.user.AppUser;

/**
 * Inicio de sesión con Google: cambia un ID token de Google por una sesión propia.
 *
 * No es @Transactional a propósito: verificar el token puede necesitar una consulta a Google, y no hay
 * que tener ocupada una conexión a la base mientras tanto. La transacción empieza en GoogleAccountService.
 */
@Service
public class GoogleLoginService {

    private final GoogleTokenVerifier tokenVerifier;
    private final GoogleAccountService accountService;
    private final JwtTokenService tokenService;

    public GoogleLoginService(GoogleTokenVerifier tokenVerifier, GoogleAccountService accountService,
            JwtTokenService tokenService) {
        this.tokenVerifier = tokenVerifier;
        this.accountService = accountService;
        this.tokenService = tokenService;
    }

    /** Devuelve el mismo JWT que el login con contraseña: el resto de la API no nota la diferencia. */
    public LoginResponse login(GoogleLoginRequest request) {
        GoogleAccount account = tokenVerifier.verify(request.credential());
        AppUser user = accountService.findAllowedUser(account);

        var authentication = UsernamePasswordAuthenticationToken.authenticated(user.getUsername(), null,
                AuthorityUtils.createAuthorityList(user.getRole().authority()));
        IssuedToken token = tokenService.issue(authentication);
        return new LoginResponse(token.value(), "Bearer", token.expiresAt(), user.getUsername(),
                user.getName(), user.getRole());
    }
}
