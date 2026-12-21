package gt.edu.cunoc.electoral.partidos.core.readmodel;

import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import java.util.List;

// Ficha de la candidatura; el historial solo llega a quien puede verlo, si no es null
public record CandidacyDetails(CandidacyView candidacy, List<ReviewRecord> history) { }
