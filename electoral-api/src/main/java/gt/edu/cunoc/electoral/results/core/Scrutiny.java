package gt.edu.cunoc.electoral.results.core;

import gt.edu.cunoc.electoral.padron.core.moduleapi.IEnrollmentStats;
import gt.edu.cunoc.electoral.padron.core.moduleapi.MunicipalityEnrollment;
import gt.edu.cunoc.electoral.results.core.port.out.ITallyRowRepository;
import gt.edu.cunoc.electoral.results.domain.Position;
import gt.edu.cunoc.electoral.results.domain.TallyRow;
import gt.edu.cunoc.electoral.voting.core.moduleapi.IBallotTally;
import gt.edu.cunoc.electoral.voting.core.moduleapi.TallyCount;
import gt.edu.cunoc.electoral.voting.core.moduleapi.TallyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

// Escrutinio automático: consolida una sola vez los conteos de voting en filas por municipio, cargo y opción,
// con ceros para las opciones sin votos. Idempotente: lo usan la reacción al cierre y la consulta de resultados
@Component
@Slf4j
public class Scrutiny {
    private final ITallyRowRepository rows;
    private final IBallotTally tally;
    private final IEnrollmentStats enrollment;

    Scrutiny(ITallyRowRepository rows, IBallotTally tally, IEnrollmentStats enrollment) {
        this.rows = rows;
        this.tally = tally;
        this.enrollment = enrollment;
    }

    public void ensureConsolidated(Long electionId) {
        if (rows.existsFor(electionId)) {
            return;
        }
        Map<String, Long> votes = tally.countsOf(electionId).stream()
                .collect(Collectors.toMap(Scrutiny::keyOf, TallyCount::votes));
        List<TallyOption> options = tally.optionsOf(electionId);
        List<TallyRow> consolidated = new ArrayList<>();
        for (MunicipalityEnrollment municipality : enrollment.enrolledByMunicipality(electionId)) {
            String code = municipality.municipalityCode();
            for (Position position : Position.values()) {
                options.stream()
                        .filter(option -> option.position().equals(position.name()))
                        .filter(option -> position == Position.PRESIDENCIA || code.equals(option.municipalityCode()))
                        .map(option -> new TallyRow(code, position, option.candidacyId(), option.candidateNames(),
                                option.partyName(), option.partyAcronym(),
                                votes.getOrDefault(key(code, position.name(), option.candidacyId()), 0L)))
                        .forEach(consolidated::add);
                consolidated.add(TallyRow.blank(code, position,
                        votes.getOrDefault(key(code, position.name(), null), 0L)));
            }
        }
        rows.insertMissing(electionId, consolidated);
        log.info("Escrutinio de la elección {} consolidado: {} filas", electionId, consolidated.size());
    }

    private static String keyOf(TallyCount count) {
        return key(count.municipalityCode(), count.position(), count.blank() ? null : count.candidacyId());
    }

    private static String key(String municipalityCode, String position, Long candidacyId) {
        return municipalityCode + "|" + position + "|" + (candidacyId == null ? "BLANCO" : candidacyId);
    }
}
