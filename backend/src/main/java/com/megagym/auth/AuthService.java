package com.megagym.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.security.JwtTokenService;
import com.megagym.security.JwtTokenService.IssuedToken;
import com.megagym.user.AppUser;
import com.megagym.user.Role;
import com.megagym.user.UserRepository;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService tokenService;
    private final LoginAttemptService loginAttempts;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthenticationManager authenticationManager, JwtTokenService tokenService,
            LoginAttemptService loginAttempts, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.loginAttempts = loginAttempts;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Verifica las credenciales y emite un JWT.
     *
     * Si son incorrectas, authenticate() lanza una AuthenticationException (BadCredentialsException,
     * DisabledException...) que GlobalExceptionHandler convierte en un 401. Si el usuario está
     * bloqueado por demasiados intentos, ni siquiera se verifica la contraseña (429).
     */
    public LoginResponse login(LoginRequest request) {
        String username = AppUser.normalizeUsername(request.username());
        loginAttempts.checkNotBlocked(username);

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, request.password()));
        } catch (AuthenticationException e) {
            loginAttempts.loginFailed(username);
            throw e;
        }
        loginAttempts.loginSucceeded(username);

        IssuedToken token = tokenService.issue(authentication);
        return new LoginResponse(token.value(), "Bearer", token.expiresAt(), authentication.getName(),
                displayName(username), Role.of(authentication));
    }

    private String displayName(String username) {
        return userRepository.findByUsername(username).map(AppUser::getName).orElse(username);
    }

    /**
     * Cambia la contraseña del usuario de la sesión.
     *
     * Si la actual es incorrecta se responde 400 y no 401: un 401 le diría al frontend que la sesión
     * venció y lo mandaría al login, cuando en realidad solo se equivocó al tipear.
     *
     * Los tokens ya emitidos siguen valiendo hasta que vencen (el servidor no guarda sesiones).
     */
    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el usuario " + username + "."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("La contraseña actual no es correcta.");
        }
        if (request.newPassword().equals(request.currentPassword())) {
            throw new BusinessRuleException("La contraseña nueva tiene que ser distinta de la actual.");
        }

        // Sin save(): la entidad está "managed" dentro de la transacción y JPA guarda el cambio solo.
        user.changePasswordHash(passwordEncoder.encode(request.newPassword()));
        log.info("El usuario \"{}\" cambió su contraseña.", username);
    }
}
