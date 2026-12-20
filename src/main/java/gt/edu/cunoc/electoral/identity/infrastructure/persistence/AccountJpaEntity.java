package gt.edu.cunoc.electoral.identity.infrastructure.persistence;

import gt.edu.cunoc.electoral.identity.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

// Representación persistente de una cuenta.
@Entity
@Table(name = "accounts", schema = "identity")
@Getter
class AccountJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(length = 100)
    private String username;

    @Column(length = 13)
    private String cui;

    @Column(length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AccountJpaEntity() { }

    AccountJpaEntity(Long id, Role role, String username, String cui, String email, String passwordHash,
            Instant createdAt) {
        this.id = id;
        this.role = role;
        this.username = username;
        this.cui = cui;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }
}
