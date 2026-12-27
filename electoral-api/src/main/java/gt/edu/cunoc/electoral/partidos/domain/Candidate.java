package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.shared.values.Cui;
import java.time.LocalDate;

// Datos del ciudadano postulado tal como los devolvió RENAP al presentar o corregir
public record Candidate(Cui cui, String names, LocalDate birthDate, boolean enabled) { }
