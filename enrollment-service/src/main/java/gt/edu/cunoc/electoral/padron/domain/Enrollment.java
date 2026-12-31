package gt.edu.cunoc.electoral.padron.domain;

import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import gt.edu.cunoc.electoral.shared.values.Cui;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.time.Instant;
import java.time.LocalDate;

// Empadronamiento: no tiene estados. Nace solo si el ciudadano es elegible y recibe un lugar en una mesa
// Conserva el municipio y la habilitación verificados para toda la elección
public class Enrollment {
    private final Long id;
    private final Long electionId;
    private final Long citizenAccountId;
    private final Cui citizenCui;
    private final MunicipalityCode municipalityCode;
    private final boolean enabledVerified;
    private AssignedTable assignedTable;
    private final Instant enrolledAt;

    public Enrollment(Long id, Long electionId, Long citizenAccountId, Cui citizenCui,
            MunicipalityCode municipalityCode, boolean enabledVerified, AssignedTable assignedTable,
            Instant enrolledAt) {
        this.id = id;
        this.electionId = electionId;
        this.citizenAccountId = citizenAccountId;
        this.citizenCui = citizenCui;
        this.municipalityCode = municipalityCode;
        this.enabledVerified = enabledVerified;
        this.assignedTable = assignedTable;
        this.enrolledAt = enrolledAt;
    }

    // Verifica la elegibilidad con los datos de RENAP; la mesa la asigna después electoral-api
    public static Enrollment request(Long electionId, Long citizenAccountId, Cui citizenCui,
            MunicipalityCode municipalityCode, boolean enabled, LocalDate birthDate, Instant electionStartsAt,
            Instant now) {
        if (!enabled) {
            throw new CitizenNotEnabledException();
        }
        if (!GuatemalaTime.isAdultOn(birthDate, electionStartsAt)) {
            throw new UnderageCitizenException();
        }
        return new Enrollment(null, electionId, citizenAccountId, citizenCui, municipalityCode, true, null, now);
    }

    public void assignTo(AssignedTable table) {
        if (!table.municipalityCode().equals(municipalityCode)) {
            throw new IllegalArgumentException("La mesa no pertenece al municipio de residencia del ciudadano");
        }
        this.assignedTable = table;
    }

    public Long getId() { return id; }
    public Long getElectionId() { return electionId; }
    public Long getCitizenAccountId() { return citizenAccountId; }
    public Cui getCitizenCui() { return citizenCui; }
    public MunicipalityCode getMunicipalityCode() { return municipalityCode; }
    public boolean isEnabledVerified() { return enabledVerified; }
    public AssignedTable getAssignedTable() { return assignedTable; }
    public Instant getEnrolledAt() { return enrolledAt; }
}
