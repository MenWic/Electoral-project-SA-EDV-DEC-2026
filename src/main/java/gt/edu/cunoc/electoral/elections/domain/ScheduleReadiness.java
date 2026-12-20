package gt.edu.cunoc.electoral.elections.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// Lo que debe estar listo para programar: estructura completa y candidaturas aprobadas que la cubren
public record ScheduleReadiness(boolean hasCenters, List<String> centersWithoutTables,
        boolean hasApprovedPresidentialCandidacy, Set<String> municipalitiesWithoutApprovedMayor) {

    public List<String> missing() {
        List<String> missing = new ArrayList<>();
        if (!hasCenters) {
            missing.add("la elección no tiene centros de votación");
        }
        if (!centersWithoutTables.isEmpty()) {
            missing.add("centros sin mesas: " + String.join(", ", centersWithoutTables));
        }
        if (!hasApprovedPresidentialCandidacy) {
            missing.add("falta una candidatura presidencial aprobada");
        }
        if (!municipalitiesWithoutApprovedMayor.isEmpty()) {
            missing.add("municipios con centros sin alcaldía aprobada: "
                    + String.join(", ", municipalitiesWithoutApprovedMayor.stream().sorted().toList()));
        }
        return missing;
    }
}
