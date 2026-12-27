package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.core.readmodel.MunicipalityEnrollment;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import java.util.List;
import java.util.Optional;

// Copia del padrón que envía enrollment-service, sin CUI
public interface IEnrolledVoterRepository {

    void saveIfAbsent(EnrolledVoter voter);

    Optional<EnrolledVoter> findVoter(Long electionId, Long citizenAccountId);

    // Incluye con cero los municipios de la elección sin empadronados
    List<MunicipalityEnrollment> enrolledByMunicipality(Long electionId);
}
