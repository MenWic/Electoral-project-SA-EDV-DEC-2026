package gt.edu.cunoc.electoral.voting.core;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.ITallyRowRepository;
import gt.edu.cunoc.electoral.voting.core.readmodel.MunicipalityEnrollment;
import gt.edu.cunoc.electoral.voting.core.readmodel.TallyCount;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.Position;
import gt.edu.cunoc.electoral.voting.domain.TallyRow;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

// Escrutinio automático: reordena las papeletas al azar y guarda los votos por municipio, cargo y opción, con ceros
// para las opciones sin votos. Ocurre una sola vez, en la transacción del cierre
@Component
class Scrutiny {
    private record Choice(String municipalityCode, Position position, Long optionId) { }

    private final ICastBallotRepository ballots;
    private final IBallotOptionRepository options;
    private final IEnrolledVoterRepository voters;
    private final ITallyRowRepository rows;

    Scrutiny(ICastBallotRepository ballots, IBallotOptionRepository options, IEnrolledVoterRepository voters,
            ITallyRowRepository rows) {
        this.ballots = ballots;
        this.options = options;
        this.voters = voters;
        this.rows = rows;
    }

    void consolidate(Long electionId) {
        ballots.shuffle(electionId);
        Map<Choice, Long> votes = ballots.countsOf(electionId).stream().collect(Collectors.toMap(
                count -> new Choice(count.municipalityCode(), count.position(), count.optionId()), TallyCount::votes));
        List<BallotOption> ballot = options.allOf(electionId);
        List<TallyRow> consolidated = new ArrayList<>();
        for (MunicipalityEnrollment municipality : voters.enrolledByMunicipality(electionId)) {
            String code = municipality.municipalityCode();
            var municipalityCode = new MunicipalityCode(code);
            ballot.stream()
                    .filter(option -> option.isOfferedIn(municipalityCode))
                    .map(option -> TallyRow.of(municipalityCode, option,
                            votes.getOrDefault(new Choice(code, option.position(), option.id()), 0L)))
                    .forEach(consolidated::add);
            for (Position position : Position.values()) {
                consolidated.add(TallyRow.blank(municipalityCode, position,
                        votes.getOrDefault(new Choice(code, position, null), 0L)));
            }
        }
        rows.insertAll(electionId, consolidated);
    }
}
