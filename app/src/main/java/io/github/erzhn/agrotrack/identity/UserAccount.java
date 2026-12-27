package io.github.erzhn.agrotrack.identity;

import java.time.Instant;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Учётная запись сотрудника. Пароль хранится только в виде хеша. */
@Entity
@Table(name = "users")
class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private String login;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Пустой конструктор нужен Hibernate, в коде он не используется. */
    protected UserAccount() {
    }

    UserAccount(String login, String passwordHash, Role role) {
        this.login = normalizeLogin(login);
        this.passwordHash = passwordHash;
        this.role = role;
        this.createdAt = Instant.now();
    }

    /** «Admin» и « admin » это один и тот же логин, поэтому приводим его к одному виду. */
    static String normalizeLogin(String login) {
        return login.trim().toLowerCase(Locale.ROOT);
    }

    String getLogin() {
        return login;
    }

    String getPasswordHash() {
        return passwordHash;
    }

    Role getRole() {
        return role;
    }

    boolean isEnabled() {
        return enabled;
    }
}
