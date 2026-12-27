package gt.edu.cunoc.electoral.identity.domain;

import gt.edu.cunoc.electoral.shared.values.Cui;
import java.time.Instant;

// La identidad del ciudadano es su CUI y la del personal es su usuario
public record Account(Long id, Role role, String username, Cui cui, String email,
        String passwordHash, Instant createdAt) {

    public static Account citizen(Cui cui, String email, String hash, Instant now) {
        return new Account(null, Role.CITIZEN, null, cui, email, hash, now);
    }

    public static Account staff(Role role, String username, String hash, Instant now) {
        if (role == Role.CITIZEN) {
            throw new IllegalArgumentException("El personal requiere un rol administrativo o de revisión.");
        }
        return new Account(null, role, username, null, null, hash, now);
    }

    @Override
    public String toString() {
        return "Account[id=" + id + ", role=" + role + "]";
    }
}
