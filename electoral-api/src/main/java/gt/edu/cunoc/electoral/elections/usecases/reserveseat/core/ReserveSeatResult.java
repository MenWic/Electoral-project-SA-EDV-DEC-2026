package gt.edu.cunoc.electoral.elections.usecases.reserveseat.core;

public record ReserveSeatResult(Long tableId, String tableCode, String centerCode, String centerName,
        String centerAddress, String departmentCode, String municipalityCode) {
}
