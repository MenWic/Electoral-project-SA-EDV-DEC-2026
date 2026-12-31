package gt.edu.cunoc.electoral.shared.errors;

import java.util.UUID;

// La operación no se realizó y no dejó nada a medias (503). Lleva su id para consultar el motivo
public class OperationNotCompletedException extends ExternalServiceException {
    private final UUID operationId;

    public OperationNotCompletedException(UUID operationId, String message) {
        super(message);
        this.operationId = operationId;
    }

    public UUID getOperationId() { return operationId; }
}
