package gt.edu.cunoc.electoral.padron.usecases.listenrollmentrequests.core;

import gt.edu.cunoc.electoral.padron.domain.SagaStatus;

public record ListEnrollmentRequestsQuery(String electionCode, SagaStatus status, int page, int size) {
}
