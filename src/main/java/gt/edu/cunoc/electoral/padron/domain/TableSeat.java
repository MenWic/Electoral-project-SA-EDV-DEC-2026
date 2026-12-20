package gt.edu.cunoc.electoral.padron.domain;

// Copia de una mesa tomada al programar la elección, con su ocupación.
// La ocupación solo sube en la base de datos con un UPDATE condicional (nunca en memoria).
public record TableSeat(Long id, Long electionId, Long tableId, String tableCode, Long centerId, String centerCode,
        String centerName, String centerAddress, String departmentCode, String municipalityCode, int capacity,
        int occupied) {

    public static TableSeat copyOf(Long electionId, Long tableId, String tableCode, Long centerId, String centerCode,
            String centerName, String centerAddress, String departmentCode, String municipalityCode, int capacity) {
        return new TableSeat(null, electionId, tableId, tableCode, centerId, centerCode, centerName, centerAddress,
                departmentCode, municipalityCode, capacity, 0);
    }

    public int available() {
        return capacity - occupied;
    }
}
