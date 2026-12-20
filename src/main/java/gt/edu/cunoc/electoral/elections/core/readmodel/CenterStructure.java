package gt.edu.cunoc.electoral.elections.core.readmodel;

import java.util.List;

// Un centro con sus mesas; la capacidad del centro es la suma de sus mesas.
public record CenterStructure(String code, String name, String address, String departmentCode,
        String municipalityCode, int capacity, List<TableCapacity> tables) {

    public record TableCapacity(String code, int capacity) { }
}
