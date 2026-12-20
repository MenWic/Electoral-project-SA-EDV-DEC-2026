package gt.edu.cunoc.electoral.elections.domain;

// Mesa de un centro; la capacidad es la cantidad máxima de ciudadanos que puede recibir.
public class VotingTable {
    private final Long id;
    private final Long centerId;
    private final String code;
    private int capacity;

    public VotingTable(Long id, Long centerId, String code, int capacity) {
        requirePositive(capacity);
        this.id = id;
        this.centerId = centerId;
        this.code = code;
        this.capacity = capacity;
    }

    public static VotingTable install(Long centerId, String code, int capacity) {
        return new VotingTable(null, centerId, Codes.normalize(code), capacity);
    }

    public void resize(int newCapacity) {
        requirePositive(newCapacity);
        this.capacity = newCapacity;
    }

    public Long getId() { return id; }
    public Long getCenterId() { return centerId; }
    public String getCode() { return code; }
    public int getCapacity() { return capacity; }

    private static void requirePositive(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("La capacidad de la mesa debe ser mayor que cero");
        }
    }
}
