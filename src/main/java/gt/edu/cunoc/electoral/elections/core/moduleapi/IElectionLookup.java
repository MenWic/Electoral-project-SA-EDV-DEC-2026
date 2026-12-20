package gt.edu.cunoc.electoral.elections.core.moduleapi;

import java.util.Optional;

// Consulta de elecciones para otros módulos: las rutas públicas usan el código; los datos internos, el id.
public interface IElectionLookup {
    Optional<ElectionSummary> findByCode(String code);

    Optional<ElectionSummary> findById(Long id);

    default ElectionSummary getByCode(String code) {
        return findByCode(code).orElseThrow(ElectionNotFoundException::new);
    }

    default ElectionSummary getById(Long id) {
        return findById(id).orElseThrow(ElectionNotFoundException::new);
    }
}
