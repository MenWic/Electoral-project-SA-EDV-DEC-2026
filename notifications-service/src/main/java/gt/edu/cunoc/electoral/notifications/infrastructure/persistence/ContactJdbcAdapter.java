package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.core.port.out.IContactRepository;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Adaptador de salida: contactos copiados de las cuentas registradas
@Repository
class ContactJdbcAdapter implements IContactRepository {
    private final JdbcClient jdbc;

    ContactJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(Long accountId, String email) {
        jdbc.sql("""
                INSERT INTO notifications.contacts (account_id, email) VALUES (:accountId, :email)
                ON CONFLICT ON CONSTRAINT pk_contacts DO UPDATE SET email = EXCLUDED.email
                """).param("accountId", accountId).param("email", email).update();
    }

    @Override
    public Optional<String> emailOf(Long accountId) {
        return jdbc.sql("SELECT email FROM notifications.contacts WHERE account_id = :accountId")
                .param("accountId", accountId).query(String.class).optional();
    }
}
