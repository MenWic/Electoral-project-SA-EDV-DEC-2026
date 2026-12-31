package gt.edu.cunoc.electoral.voting.domain;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;

// Copia de un empadronado con lo mínimo para votar: la cuenta, su mesa y su municipio. Nunca su CUI
public record EnrolledVoter(Long electionId, Long citizenAccountId, Long tableId, MunicipalityCode municipalityCode) {
}
