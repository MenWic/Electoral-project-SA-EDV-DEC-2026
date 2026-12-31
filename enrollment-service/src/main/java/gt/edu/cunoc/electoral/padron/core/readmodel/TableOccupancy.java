package gt.edu.cunoc.electoral.padron.core.readmodel;

// Lugares de las mesas filtradas. Uno reservado cuenta como ocupado aunque su empadronamiento no haya terminado
public record TableOccupancy(long capacity, long occupied, long available) {
}
