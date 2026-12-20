package gt.edu.cunoc.electoral.identity.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Consultas por las dos claves alternativas de acceso.
interface AccountJpaRepository extends JpaRepository<AccountJpaEntity, Long> {
    Optional<AccountJpaEntity> findByUsername(String username);

    Optional<AccountJpaEntity> findByCui(String cui);
}
