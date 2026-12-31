package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

// Acceso JPA al padrón
interface EnrollmentJpaRepository extends JpaRepository<EnrollmentJpaEntity, Long> {

    boolean existsByElectionIdAndCitizenAccountId(Long electionId, Long citizenAccountId);
}
