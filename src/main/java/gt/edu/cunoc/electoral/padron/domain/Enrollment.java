package gt.edu.cunoc.electoral.padron.domain;

import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.Instant;
import java.time.LocalDate;

// Empadronamiento: no tiene estados. Nace solo si el ciudadano es elegible y recibe un lugar en una mesa.
// Conserva el municipio y la habilitación verificados para toda la elección.
public class Enrollment {
    private final Long id;
    private final Long electionId;
    private final Long citizenAccountId;
    private final String citizenCui;
    private final String municipalityCode;
    private final boolean enabledVerified;
    private Long tableSeatId;
    private final Instant enrolledAt;

    public Enrollment(Long id, Long electionId, Long citizenAccountId, String citizenCui, String municipalityCode,
            boolean enabledVerified, Long tableSeatId, Instant enrolledAt) {
        this.id = id;
        this.electionId = electionId;
        this.citizenAccountId = citizenAccountId;
        this.citizenCui = citizenCui;
        this.municipalityCode = municipalityCode;
        this.enabledVerified = enabledVerified;
        this.tableSeatId = tableSeatId;
        this.enrolledAt = enrolledAt;
    }

    // Verifica la elegibilidad con los datos de RENAP; la mesa se asigna después, dentro de la transacción.
    public static Enrollment request(Long electionId, Long citizenAccountId, String citizenCui,
            String municipalityCode, boolean enabled, LocalDate birthDate, Instant electionStartsAt, Instant now) {
        if (!enabled) {
            throw new CitizenNotEnabledException();
        }
        if (!GuatemalaTime.isAdultOn(birthDate, electionStartsAt)) {
            throw new UnderageCitizenException();
        }
        return new Enrollment(null, electionId, citizenAccountId, citizenCui, municipalityCode, true, null, now);
    }

    public void assignTo(TableSeat seat) {
        if (!seat.municipalityCode().equals(municipalityCode)) {
            throw new IllegalArgumentException("La mesa no pertenece al municipio de residencia del ciudadano");
        }
        this.tableSeatId = seat.id();
    }

    public Long getId() { return id; }
    public Long getElectionId() { return electionId; }
    public Long getCitizenAccountId() { return citizenAccountId; }
    public String getCitizenCui() { return citizenCui; }
    public String getMunicipalityCode() { return municipalityCode; }
    public boolean isEnabledVerified() { return enabledVerified; }
    public Long getTableSeatId() { return tableSeatId; }
    public Instant getEnrolledAt() { return enrolledAt; }
}
