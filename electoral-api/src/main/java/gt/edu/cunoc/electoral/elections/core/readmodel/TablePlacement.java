package gt.edu.cunoc.electoral.elections.core.readmodel;

// Una mesa con los datos de su centro y sus lugares
public record TablePlacement(Long tableId, String tableCode, String centerCode, String centerName,
        String centerAddress, String departmentCode, String municipalityCode, int capacity, int occupied) {

    public int available() {
        return capacity - occupied;
    }

    public boolean hasFreeSeats() {
        return available() > 0;
    }
}
