package gt.edu.cunoc.electoral.elections.core.moduleapi;

// Fase y reloj evaluados en un solo lugar. Si la operación no aplica lanza
// ElectionOperationNotAllowedException (409); si la elección no existe, ElectionNotFoundException (404).
public interface IElectionGuard {

    // Sin bloqueo: para fallar rápido antes de llamar a RENAP o subir archivos.
    void check(Long electionId, ElectionOperation operation);

    // Toma FOR SHARE sobre la elección hasta el commit; exige una transacción activa.
    void lockAndCheck(Long electionId, ElectionOperation operation);
}
