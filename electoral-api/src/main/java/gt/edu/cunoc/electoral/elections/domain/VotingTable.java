package gt.edu.cunoc.electoral.elections.domain;

// Mesa de un centro: protege que nunca se ocupen más lugares que su capacidad
public class VotingTable {
    private final Long id;
    private final Long centerId;
    private final String code;
    private int capacity;
    private int occupied;

    public VotingTable(Long id, Long centerId, String code, int capacity, int occupied) {
        requirePositive(capacity);
        this.id = id;
        this.centerId = centerId;
        this.code = code;
        this.capacity = capacity;
        this.occupied = occupied;
    }

    public static VotingTable install(Long centerId, String code, int capacity) {
        return new VotingTable(null, centerId, Codes.normalize(code), capacity, 0);
    }

    public void resize(int newCapacity) {
        requirePositive(newCapacity);
        if (newCapacity < occupied) {
            throw new IllegalArgumentException("La capacidad de la mesa no puede ser menor que sus lugares ocupados");
        }
        this.capacity = newCapacity;
    }

    public void reserve() {
        if (occupied >= capacity) {
            throw new VotingTableFullException();
        }
        occupied++;
    }

    public void release() {
        if (occupied == 0) {
            throw new IllegalStateException("La mesa no tiene lugares ocupados que liberar");
        }
        occupied--;
    }

    public Long getId() { return id; }
    public Long getCenterId() { return centerId; }
    public String getCode() { return code; }
    public int getCapacity() { return capacity; }
    public int getOccupied() { return occupied; }

    private static void requirePositive(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("La capacidad de la mesa debe ser mayor que cero");
        }
    }
}
