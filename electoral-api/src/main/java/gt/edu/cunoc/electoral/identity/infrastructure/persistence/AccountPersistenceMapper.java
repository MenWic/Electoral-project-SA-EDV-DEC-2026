package gt.edu.cunoc.electoral.identity.infrastructure.persistence;

import gt.edu.cunoc.electoral.identity.domain.Account;
import gt.edu.cunoc.electoral.shared.values.Cui;

// Traduce entre la cuenta de dominio y la fila persistida
final class AccountPersistenceMapper {
    private AccountPersistenceMapper() { }

    static AccountJpaEntity toEntity(Account account) {
        return new AccountJpaEntity(account.id(), account.role(), account.username(),
                account.cui() == null ? null : account.cui().value(),
                account.email(), account.passwordHash(), account.createdAt());
    }

    static Account toDomain(AccountJpaEntity row) {
        return new Account(row.getId(), row.getRole(), row.getUsername(),
                row.getCui() == null ? null : new Cui(row.getCui()),
                row.getEmail(), row.getPasswordHash(), row.getCreatedAt());
    }
}
