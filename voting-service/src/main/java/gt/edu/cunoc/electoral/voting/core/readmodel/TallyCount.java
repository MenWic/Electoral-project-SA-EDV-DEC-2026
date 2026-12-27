package gt.edu.cunoc.electoral.voting.core.readmodel;

import gt.edu.cunoc.electoral.voting.domain.Position;

// Votos de una opción para un cargo en un municipio. Sin opción es el voto en blanco
public record TallyCount(String municipalityCode, Position position, Long optionId, long votes) {
}
