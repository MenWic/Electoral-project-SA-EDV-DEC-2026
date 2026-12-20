package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.partidos.core.CandidateFields;
import gt.edu.cunoc.electoral.partidos.core.PartyFields;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ApprovedCandidacy;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidateView;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import java.util.List;
import java.util.Set;

// Proyecciones de lectura con filtros resueltos por el caso de uso.
public interface IRequestQueries {
    boolean partyConflict(Long election, Long except, PartyFields fields, Long owner);

    boolean candidateConflict(Long election, Long except, CandidateFields fields, Long party);

    boolean activeMayor(Long election, String municipality);

    boolean approvedPresident(Long election);

    Set<String> approvedMunicipalities(Long election);

    List<ApprovedCandidacy> approved(Long election);

    List<PartyView> parties(Long election, String status, Long owner, int size, long offset);

    List<CandidateView> candidates(Long election, String status, Long owner, String position,
            String municipality, int size, long offset);
}
