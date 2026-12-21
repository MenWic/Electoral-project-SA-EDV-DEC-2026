package gt.edu.cunoc.electoral.partidos.core.readmodel;

import java.util.List;

// Solicitudes del representante en una elección, con su historial
public record OwnRequests(List<PartyDetails> parties, List<CandidacyDetails> candidacies) { }
