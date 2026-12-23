package com.megagym.user;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Le dice a Spring Security cómo encontrar un usuario por su nombre: lo busca en la tabla users.
 *
 * UserDetailsService es una interfaz de Spring Security con un solo método. Al haber un bean que la
 * implementa, Spring Security lo usa para el login (en el próximo paso) y deja de crear el usuario
 * "user" con contraseña aleatoria que genera por defecto.
 *
 * UserDetails es la forma en que Spring Security "ve" a un usuario: nombre, hash, permisos y si está
 * habilitado. Se arma con el builder de su clase User a partir de nuestra entidad AppUser.
 */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository repository;

    public DatabaseUserDetailsService(UserRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        AppUser user = repository.findByUsername(AppUser.normalizeUsername(username))
                .orElseThrow(() -> new UsernameNotFoundException("No existe el usuario " + username));

        return User.withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .authorities(user.getRole().authority())
                .disabled(!user.isActive())
                .build();
    }
}
