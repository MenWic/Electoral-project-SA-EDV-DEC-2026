package gt.edu.cunoc.electoral.padron.core.readmodel;

public record TableOccupancy(String municipalityCode, String centerCode, String centerName, String tableCode,
        int capacity, int occupied, int available) {
}
