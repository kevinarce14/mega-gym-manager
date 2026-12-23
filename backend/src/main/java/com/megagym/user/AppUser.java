package com.megagym.user;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Un usuario que puede iniciar sesión (tabla "users").
 *
 * Se llama AppUser y no User para no confundirse con org.springframework.security.core.userdetails.User,
 * una clase de Spring Security que vamos a usar en el próximo paso.
 *
 * Guarda el HASH de la contraseña, nunca la contraseña. Para cambiarla se pasa un hash ya calculado:
 * esta clase no sabe nada de BCrypt (eso es responsabilidad del PasswordEncoder).
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50, unique = true)
    private String username;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    private boolean active = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public AppUser(String username, String passwordHash, Role role) {
        this.username = normalizeUsername(username);
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public void changePasswordHash(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    /** Los nombres de usuario no distinguen mayúsculas: "Kevin" y "kevin" son el mismo. */
    public static String normalizeUsername(String username) {
        return username.strip().toLowerCase();
    }
}
