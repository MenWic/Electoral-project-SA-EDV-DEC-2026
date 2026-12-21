package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core;

import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.port.out.INotificationQueryRepository;
import gt.edu.cunoc.electoral.shared.errors.InvalidInputException;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

// Restringe el campo de orden antes de consultar el registro
class ListNotificationsUseCaseTests {
    @Test
    void rejectsUnknownSort() {
        var reader = mock(INotificationQueryRepository.class);
        var query = new ListNotificationsQuery(null, null, 0, 10, "recipient");
        assertThatThrownBy(() -> new ListNotificationsUseCase(reader).execute(query))
                .isInstanceOf(InvalidInputException.class);
        verifyNoInteractions(reader);
    }
}
