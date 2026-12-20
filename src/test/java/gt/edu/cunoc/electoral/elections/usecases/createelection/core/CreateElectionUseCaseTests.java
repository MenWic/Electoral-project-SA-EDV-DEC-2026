package gt.edu.cunoc.electoral.elections.usecases.createelection.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.electoral.elections.core.exception.UnpublishedElectionExistsException;
import gt.edu.cunoc.electoral.elections.domain.InvalidElectionCalendarException;
import gt.edu.cunoc.electoral.elections.support.InMemoryElectionRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CreateElectionUseCaseTests {
    private static final Instant T0 = Instant.parse("2027-03-01T12:00:00Z");

    private final InMemoryElectionRepository elections = new InMemoryElectionRepository();
    private final CreateElectionUseCase useCase = new CreateElectionUseCase(elections);

    @Test
    void createsElectionInConfigurationWithNormalizedCode() {
        var created = useCase.execute(command(" gt-2027 "));

        assertThat(created.code()).isEqualTo("GT-2027");
        assertThat(created.status()).isEqualTo("CONFIGURACION");
        assertThat(elections.findByCode("GT-2027")).isPresent();
    }

    @Test
    void rejectsSecondElectionWhileOneIsUnpublished() {
        useCase.execute(command("GT-2027"));

        assertThatThrownBy(() -> useCase.execute(command("GT-2031")))
                .isInstanceOf(UnpublishedElectionExistsException.class);
    }

    @Test
    void rejectsCalendarOutOfOrder() {
        var command = new CreateElectionCommand("GT-2027", "Generales", T0, T0, T0, T0, T0);

        assertThatThrownBy(() -> useCase.execute(command)).isInstanceOf(InvalidElectionCalendarException.class);
        assertThat(elections.existsUnpublished()).isFalse();
    }

    private static CreateElectionCommand command(String code) {
        return new CreateElectionCommand(code, " Generales 2027 ", T0, T0.plusSeconds(60), T0.plusSeconds(120),
                T0.plusSeconds(180), T0.plusSeconds(240));
    }
}
