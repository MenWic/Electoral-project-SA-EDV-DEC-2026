package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRepository;
import gt.edu.cunoc.electoral.padron.domain.Enrollment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// Solo en el perfil demo: el registro de un CUI reservado falla siempre, después de reservar su lugar, para mostrar
// la compensación. Los demás ciudadanos usan el adaptador real
@Component
@Primary
@Profile("demo")
class FailingEnrollmentDemoAdapter implements IEnrollmentRepository {
    private final EnrollmentPersistenceAdapter enrollments;
    private final String failingCui;

    FailingEnrollmentDemoAdapter(EnrollmentPersistenceAdapter enrollments,
            @Value("${electoral.demo.failing-cui}") String failingCui) {
        this.enrollments = enrollments;
        this.failingCui = failingCui;
    }

    @Override
    public Enrollment save(Enrollment enrollment) {
        if (failingCui.equals(enrollment.getCitizenCui().value())) {
            throw new IllegalStateException("Fallo provocado por el perfil demo");
        }
        return enrollments.save(enrollment);
    }

    @Override
    public boolean existsFor(Long electionId, Long citizenAccountId) {
        return enrollments.existsFor(electionId, citizenAccountId);
    }
}
