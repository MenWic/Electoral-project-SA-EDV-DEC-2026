package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.domain.AssignedTable;
import gt.edu.cunoc.electoral.padron.domain.Enrollment;

// Traduce entre el dominio y la entidad JPA de empadronamientos
final class EnrollmentPersistenceMapper {
    private EnrollmentPersistenceMapper() { }

    static EnrollmentJpaEntity toEntity(Enrollment enrollment) {
        AssignedTable table = enrollment.getAssignedTable();
        return new EnrollmentJpaEntity(enrollment.getId(), enrollment.getElectionId(),
                enrollment.getCitizenAccountId(), enrollment.getCitizenCui(), enrollment.isEnabledVerified(),
                table.tableId(), table.tableCode(), table.centerCode(), table.centerName(), table.centerAddress(),
                table.departmentCode(), enrollment.getMunicipalityCode(), enrollment.getEnrolledAt());
    }

    static Enrollment toDomain(EnrollmentJpaEntity entity) {
        var table = new AssignedTable(entity.getTableId(), entity.getTableCode(), entity.getCenterCode(),
                entity.getCenterName(), entity.getCenterAddress(), entity.getDepartmentCode(),
                entity.getMunicipalityCode());
        return new Enrollment(entity.getId(), entity.getElectionId(), entity.getCitizenAccountId(),
                entity.getCitizenCui(), entity.getMunicipalityCode(), entity.isEnabledVerified(), table,
                entity.getEnrolledAt());
    }
}
