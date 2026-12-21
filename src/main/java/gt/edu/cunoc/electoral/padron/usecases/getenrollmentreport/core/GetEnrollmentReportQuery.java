package gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;

public record GetEnrollmentReportQuery(String electionCode, EnrollmentFilter filter, int page, int size) {
}
