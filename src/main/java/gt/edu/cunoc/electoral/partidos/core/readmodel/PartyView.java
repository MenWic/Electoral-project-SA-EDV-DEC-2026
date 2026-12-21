package gt.edu.cunoc.electoral.partidos.core.readmodel;

// Ficha pública de un partido, sin datos del representante
public record PartyView(Long id, String name, String acronym, String phone, String status) { }
