package gt.edu.cunoc.electoral.padron.usecases.myenrollment.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import gt.edu.cunoc.electoral.padron.usecases.myenrollment.core.GetMyEnrollmentQuery;
import gt.edu.cunoc.electoral.padron.usecases.myenrollment.core.GetMyEnrollmentUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.OffsetDateTime;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class GetMyEnrollmentEndpoint {
    private final GetMyEnrollmentUseCase useCase;

    GetMyEnrollmentEndpoint(GetMyEnrollmentUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/enrollments/me")
    @PreAuthorize("hasRole('CITIZEN')")
    public GetMyEnrollmentResponse get(@PathVariable String electionCode, Authentication authentication) {
        EnrollmentPlacement placement = useCase.execute(
                new GetMyEnrollmentQuery(electionCode, Actor.from(authentication).accountId()));
        return new GetMyEnrollmentResponse(placement.municipalityCode(), placement.centerCode(), placement.centerName(),
                placement.centerAddress(), placement.tableCode(), GuatemalaTime.toOffset(placement.enrolledAt()));
    }

    private record GetMyEnrollmentResponse(String municipalityCode, String centerCode, String centerName,
            String centerAddress, String tableCode, OffsetDateTime enrolledAt) {
    }
}
