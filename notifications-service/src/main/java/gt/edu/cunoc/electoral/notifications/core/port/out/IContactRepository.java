package gt.edu.cunoc.electoral.notifications.core.port.out;

import java.util.Optional;

// Copia local del correo de cada cuenta; el dueño del dato es electoral-api
public interface IContactRepository {
    void save(Long accountId, String email);

    Optional<String> emailOf(Long accountId);
}
