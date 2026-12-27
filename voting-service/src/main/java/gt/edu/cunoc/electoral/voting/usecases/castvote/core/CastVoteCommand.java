package gt.edu.cunoc.electoral.voting.usecases.castvote.core;

import gt.edu.cunoc.electoral.voting.domain.Selection;
import java.util.List;

public record CastVoteCommand(String electionCode, Long citizenAccountId, List<Selection> selections) {
}
