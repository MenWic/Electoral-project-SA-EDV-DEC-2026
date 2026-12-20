package gt.edu.cunoc.electoral.partidos.core.readmodel;

import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import java.util.List;

// Ficha privada y trazabilidad de una solicitud.
public record RequestHistory(Object request, List<ReviewRecord> history) { }
