package gt.edu.cunoc.electoral.voting.domain;

// Quién votó y en qué mesa. No guarda hora ni referencia a la papeleta
public record Participation(Long electionId, Long citizenAccountId, Long tableId) {
}
