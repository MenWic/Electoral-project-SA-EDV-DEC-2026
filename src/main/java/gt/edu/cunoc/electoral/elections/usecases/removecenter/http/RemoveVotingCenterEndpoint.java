package gt.edu.cunoc.electoral.elections.usecases.removecenter.http;

import gt.edu.cunoc.electoral.elections.usecases.removecenter.core.RemoveVotingCenterCommand;
import gt.edu.cunoc.electoral.elections.usecases.removecenter.core.RemoveVotingCenterUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: eliminar un centro responde 204 sin cuerpo.
@RestController
class RemoveVotingCenterEndpoint {
    private final RemoveVotingCenterUseCase useCase;

    RemoveVotingCenterEndpoint(RemoveVotingCenterUseCase useCase) {
        this.useCase = useCase;
    }

    @DeleteMapping("/api/v1/elections/{electionCode}/centers/{centerCode}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> remove(@PathVariable String electionCode, @PathVariable String centerCode) {
        useCase.execute(new RemoveVotingCenterCommand(electionCode, centerCode));
        return ResponseEntity.noContent().build();
    }
}
