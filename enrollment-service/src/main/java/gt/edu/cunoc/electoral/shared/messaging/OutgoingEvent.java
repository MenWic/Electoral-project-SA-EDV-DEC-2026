package gt.edu.cunoc.electoral.shared.messaging;

// Hecho confirmado que otros servicios deben conocer. Los campos del record son los datos que viajan
public interface OutgoingEvent {
    // Nombre del evento en el catálogo; también es su routing key
    String type();

    // Sube solo si un cambio rompe a los consumidores
    default int version() {
        return 1;
    }
}
