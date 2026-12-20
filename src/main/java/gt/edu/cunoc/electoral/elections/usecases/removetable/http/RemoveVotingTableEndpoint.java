package gt.edu.cunoc.electoral.elections.usecases.removetable.http;

import gt.edu.cunoc.electoral.elections.usecases.removetable.core.RemoveVotingTableCommand;
import gt.edu.cunoc.electoral.elections.usecases.removetable.core.RemoveVotingTableUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: eliminar una mesa responde 204 sin cuerpo.
@RestController
class RemoveVotingTableEndpoint {
    private final RemoveVotingTableUseCase useCase;

    RemoveVotingTableEndpoint(RemoveVotingTableUseCase useCase) {
        this.useCase = useCase;
    }

    @DeleteMapping("/api/v1/elections/{electionCode}/centers/{centerCode}/tables/{tableCode}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> remove(@PathVariable String electionCode, @PathVariable String centerCode,
            @PathVariable String tableCode) {
        useCase.execute(new RemoveVotingTableCommand(electionCode, centerCode, tableCode));
        return ResponseEntity.noContent().build();
    }
}
