package gt.edu.cunoc.electoral.elections.core.port.out;

import gt.edu.cunoc.electoral.elections.domain.Election;
import java.util.List;
import java.util.Optional;

// Puerto de salida: lo define el core y lo implementa el adaptador de persistencia
public interface IElectionRepository {

    Election save(Election election);

    Optional<Election> findById(Long id);

    Optional<Election> findByCode(String code);

    // FOR SHARE: las operaciones de otros módulos no se esperan entre sí, pero sí esperan a una transición
    Optional<Election> findByIdForShare(Long id);

    // Bloqueo exclusivo: transiciones y cambios de estructura
    Optional<Election> findByCodeForUpdate(String code);

    Optional<Election> findByIdForUpdate(Long id);

    boolean existsUnpublished();

    List<Election> findAllNewestFirst();
}
