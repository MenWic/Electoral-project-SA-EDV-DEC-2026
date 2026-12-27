package gt.edu.cunoc.electoral.shared.errors;

import java.util.UUID;

// Otro servicio no respondió a tiempo y la operación todavía se está deshaciendo (504). Lleva su id para consultarla
public class OperationPendingException extends ApplicationException {
    private final UUID operationId;

    public OperationPendingException(UUID operationId, String message) {
        super(message);
        this.operationId = operationId;
    }

    public UUID getOperationId() { return operationId; }
}
