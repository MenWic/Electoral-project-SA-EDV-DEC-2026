package gt.edu.cunoc.electoral.padron.usecases.report.core;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;

public record GetEnrollmentReportQuery(String electionCode, EnrollmentFilter filter, int page, int size) {
}
