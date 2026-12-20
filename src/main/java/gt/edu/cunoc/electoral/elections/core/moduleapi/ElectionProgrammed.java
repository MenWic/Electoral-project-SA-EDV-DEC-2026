package gt.edu.cunoc.electoral.elections.core.moduleapi;

// La elección pasó a PROGRAMADA: su estructura de centros y mesas y su papeleta quedan congeladas.
// Se publica dentro de la transacción y los módulos reaccionan después del commit.
public record ElectionProgrammed(Long electionId) {
}
