package gt.edu.cunoc.electoral.identity.infrastructure.persistence;

import gt.edu.cunoc.electoral.identity.core.exception.CitizenAlreadyRegisteredException;
import gt.edu.cunoc.electoral.identity.core.moduleapi.AccountContact;
import gt.edu.cunoc.electoral.identity.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.electoral.identity.core.port.out.IAccountRepository;
import gt.edu.cunoc.electoral.identity.domain.Account;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Persiste cuentas y resuelve por restricción las altas concurrentes.
@Component
class AccountPersistenceAdapter implements IAccountRepository, IAccountLookup {
    private final AccountJpaRepository accounts;
    private final JdbcClient jdbc;

    AccountPersistenceAdapter(AccountJpaRepository accounts, JdbcClient jdbc) {
        this.accounts = accounts;
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Account> findByCui(String cui) {
        return accounts.findByCui(cui).map(AccountPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Account> findByUsername(String username) {
        return accounts.findByUsername(username).map(AccountPersistenceMapper::toDomain);
    }

    @Override
    @Transactional
    public Account register(Account citizen) {
        try {
            return AccountPersistenceMapper.toDomain(
                    accounts.saveAndFlush(AccountPersistenceMapper.toEntity(citizen)));
        } catch (DataIntegrityViolationException violation) {
            if (ConstraintNames.matches(violation, "uk_accounts_cui")) {
                throw new CitizenAlreadyRegisteredException();
            }
            throw violation;
        }
    }

    @Override
    public void addStaffIfAbsent(Account staff) {
        jdbc.sql("""
                INSERT INTO identity.accounts (role, username, password_hash, created_at)
                VALUES (:role, :username, :hash, :created)
                ON CONFLICT ON CONSTRAINT uk_accounts_username DO NOTHING
                """)
                .param("role", staff.role().name()).param("username", staff.username())
                .param("hash", staff.passwordHash()).param("created", java.sql.Timestamp.from(staff.createdAt()))
                .update();
    }

    @Override
    public Optional<AccountContact> contactOf(Long accountId) {
        return jdbc.sql("SELECT id AS account_id, email FROM identity.accounts WHERE id = :id AND email IS NOT NULL")
                .param("id", accountId).query(AccountContact.class).optional();
    }
}
