package gt.edu.cunoc.electoral.voting.core.event;

// Lo que voting usa de EmpadronamientoConfirmado, que publica enrollment-service
public record CitizenEnrolled(Long electionId, Long citizenAccountId, Long tableId, String municipalityCode) {
}
