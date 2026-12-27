package gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import java.util.Optional;

// occupancy vacía: electoral-api no respondió y el reporte sale sin capacidad ni disponibles
public record GetEnrollmentReportResult(EnrollmentPage page, Optional<TableOccupancy> occupancy) {
}
