package gt.edu.cunoc.electoral.partidos.core.readmodel;

import java.util.List;

// Trámites del representante en la elección.
public record OwnRequests(List<RequestHistory> parties, List<RequestHistory> candidacies) { }
