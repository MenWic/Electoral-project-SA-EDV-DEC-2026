package gt.edu.cunoc.electoral.elections.core.readmodel;

// Lugares de un conjunto de mesas. Los reservados cuentan como ocupados aunque el empadronamiento no haya terminado
public record OccupancySummary(long capacity, long occupied) {

    public long available() {
        return capacity - occupied;
    }
}
