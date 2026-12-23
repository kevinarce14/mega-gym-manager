package com.megagym.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.megagym.security.JwtTokenService;
import com.megagym.security.JwtTokenService.IssuedToken;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService tokenService;

    public AuthService(AuthenticationManager authenticationManager, JwtTokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    /**
     * Verifica las credenciales y emite un JWT.
     *
     * Si son incorrectas, authenticate() lanza una AuthenticationException (BadCredentialsException,
     * DisabledException...) que GlobalExceptionHandler convierte en un 401.
     */
    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));

        IssuedToken token = tokenService.issue(authentication);
        return new LoginResponse(token.value(), "Bearer", token.expiresAt(), authentication.getName());
    }
}
