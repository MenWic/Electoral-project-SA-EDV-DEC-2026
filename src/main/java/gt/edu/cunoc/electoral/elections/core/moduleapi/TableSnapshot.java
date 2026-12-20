package gt.edu.cunoc.electoral.elections.core.moduleapi;

// Una mesa con los datos de su centro, tal como queda congelada al programar la elección.
public record TableSnapshot(Long tableId, String tableCode, int capacity, Long centerId, String centerCode,
        String centerName, String centerAddress, String departmentCode, String municipalityCode) {
}
