package gt.edu.cunoc.electoral.partidos.core.readmodel;

// Ficha sin datos personales del representante.
public record PartyView(Long id, String name, String acronym, String phone, String status) { }
