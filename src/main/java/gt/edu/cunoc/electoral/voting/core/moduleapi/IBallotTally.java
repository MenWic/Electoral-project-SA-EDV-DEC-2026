package gt.edu.cunoc.electoral.voting.core.moduleapi;

import java.util.List;

// Conteos agregados para results, nunca papeletas individuales. Se pide con la elección ya cerrada
public interface IBallotTally {
    List<TallyCount> countsOf(Long electionId);
}
