package gt.edu.cunoc.electoral.elections.support;

import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.domain.Codes;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionStatus;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

// Doble en memoria del repositorio de elecciones para pruebas unitarias de casos de uso
public class InMemoryElectionRepository implements IElectionRepository {
    private final List<Election> stored = new ArrayList<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public Election save(Election election) {
        Election persisted = election.getId() != null ? election : new Election(ids.incrementAndGet(),
                election.getCode(), election.getName(), election.getCalendar(), election.getStatus());
        stored.removeIf(e -> e.getId().equals(persisted.getId()));
        stored.add(persisted);
        return persisted;
    }

    @Override
    public Optional<Election> findById(Long id) {
        return stored.stream().filter(e -> e.getId().equals(id)).findFirst();
    }

    @Override
    public Optional<Election> findByCode(String code) {
        return stored.stream().filter(e -> e.getCode().equals(Codes.normalize(code))).findFirst();
    }

    @Override
    public Optional<Election> findByIdForShare(Long id) {
        return findById(id);
    }

    @Override
    public Optional<Election> findByCodeForUpdate(String code) {
        return findByCode(code);
    }

    @Override
    public Optional<Election> findByIdForUpdate(Long id) {
        return findById(id);
    }

    @Override
    public boolean existsUnpublished() {
        return stored.stream().anyMatch(e -> !e.isIn(ElectionStatus.PUBLICADA));
    }

    @Override
    public List<Election> findAllNewestFirst() {
        return stored.stream().sorted(Comparator.comparing(Election::getId).reversed()).toList();
    }
}
