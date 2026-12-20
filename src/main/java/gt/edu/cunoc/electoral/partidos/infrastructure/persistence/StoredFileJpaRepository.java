package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

// Operaciones JPA sobre stored_files.
interface StoredFileJpaRepository extends JpaRepository<StoredFileJpaEntity, Long> {}
