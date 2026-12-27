package gt.edu.cunoc.electoral.partidos.domain;

import java.time.LocalDate;

// Datos del ciudadano postulado tal como los devolvió RENAP al presentar o corregir
public record Candidate(String cui, String names, LocalDate birthDate, boolean enabled) { }
