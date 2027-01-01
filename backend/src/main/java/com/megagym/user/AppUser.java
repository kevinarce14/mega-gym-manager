package com.megagym.user;

import java.time.Instant;
import java.util.Locale;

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

    /** El de un empleado es el email con el que se registró. */
    @Column(nullable = false, length = 254, unique = true)
    private String username;

    /** Null en los empleados: entran solo con Google. */
    @Column(length = 100)
    private String passwordHash;

    /** El nombre de la persona. Null: se muestra el usuario. */
    @Column(length = 80)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    private boolean active = true;

    /** Un empleado que usó la invitación y espera la aprobación del dueño. Mientras tanto, active es false. */
    private boolean pending;

    /** La cuenta de Google con la que puede entrar, en minúsculas. Null: solo con contraseña. */
    @Column(length = 254, unique = true)
    private String email;

    /** El id fijo de esa cuenta ("sub"). Null hasta que entra con Google por primera vez. */
    @Column(unique = true)
    private String googleSub;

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

    /** Alta con el QR: queda registrado, pero sin acceso hasta que el dueño lo apruebe. */
    public static AppUser pendingEmployee(String name, String email, String googleSub) {
        AppUser user = new AppUser(email, null, Role.EMPLOYEE);
        user.changeEmail(email);
        user.linkGoogleAccount(googleSub);
        user.requestAccess(name);
        return user;
    }

    /** Solo un empleado sin acceso, y con su misma cuenta: un email reutilizado por otra persona no alcanza. */
    public boolean canBeInvitedWith(String googleSub) {
        return role == Role.EMPLOYEE && !active && googleSub.equals(this.googleSub);
    }

    public void requestAccess(String name) {
        this.displayName = name;
        this.pending = true;
        this.active = false;
    }

    public void approve() {
        this.pending = false;
        this.active = true;
    }

    public void revoke() {
        this.pending = false;
        this.active = false;
    }

    public void rename(String newDisplayName) {
        this.displayName = newDisplayName;
    }

    /** Cómo se lo muestra en las pantallas: "Cobró: Juan Pérez". */
    public String getName() {
        return displayName != null ? displayName : username;
    }

    public void changePasswordHash(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    /** Cambia la cuenta de Google habilitada. El id guardado era de la cuenta anterior: se borra. */
    public void changeEmail(String newEmail) {
        this.email = newEmail == null ? null : normalizeEmail(newEmail);
        this.googleSub = null;
    }

    public void linkGoogleAccount(String googleSub) {
        this.googleSub = googleSub;
    }

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** Los nombres de usuario no distinguen mayúsculas: "Kevin" y "kevin" son el mismo. */
    public static String normalizeUsername(String username) {
        return username.strip().toLowerCase();
    }
}
