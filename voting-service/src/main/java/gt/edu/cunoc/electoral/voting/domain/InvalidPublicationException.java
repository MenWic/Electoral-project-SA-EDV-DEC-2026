package gt.edu.cunoc.electoral.voting.domain;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

// Publicación repetida o fuera de orden
public class InvalidPublicationException extends ConflictException {
    public InvalidPublicationException(String reason) {
        super(reason);
    }
}
