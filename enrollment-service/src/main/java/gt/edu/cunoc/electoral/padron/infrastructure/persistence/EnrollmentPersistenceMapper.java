package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.domain.AssignedTable;
import gt.edu.cunoc.electoral.padron.domain.Enrollment;
import gt.edu.cunoc.electoral.shared.values.Cui;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;

// Traduce entre el dominio y la entidad JPA de empadronamientos
final class EnrollmentPersistenceMapper {
    private EnrollmentPersistenceMapper() { }

    static EnrollmentJpaEntity toEntity(Enrollment enrollment) {
        AssignedTable table = enrollment.getAssignedTable();
        return new EnrollmentJpaEntity(enrollment.getId(), enrollment.getElectionId(),
                enrollment.getCitizenAccountId(), enrollment.getCitizenCui().value(), enrollment.isEnabledVerified(),
                table.tableId(), table.tableCode(), table.centerCode(), table.centerName(), table.centerAddress(),
                table.departmentCode(), enrollment.getMunicipalityCode().value(), enrollment.getEnrolledAt());
    }

    static Enrollment toDomain(EnrollmentJpaEntity entity) {
        var municipality = new MunicipalityCode(entity.getMunicipalityCode());
        var table = new AssignedTable(entity.getTableId(), entity.getTableCode(), entity.getCenterCode(),
                entity.getCenterName(), entity.getCenterAddress(), entity.getDepartmentCode(),
                municipality);
        return new Enrollment(entity.getId(), entity.getElectionId(), entity.getCitizenAccountId(),
                new Cui(entity.getCitizenCui()), municipality, entity.isEnabledVerified(), table,
                entity.getEnrolledAt());
    }
}
