package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.partidos.core.exception.IneligibleException;
import gt.edu.cunoc.electoral.shared.errors.PayloadTooLargeException;

// El contenido determina el tipo real y la extensión de almacenamiento.
public enum FileKind {
    LOGO, PHOTO, LEGAL_DOCUMENT;

    public String detect(byte[] bytes) {
        boolean pdf = this == LEGAL_DOCUMENT;
        if (bytes.length > (pdf ? 5 : 2) * 1024 * 1024) {
            throw new PayloadTooLargeException(pdf ? "El PDF supera 5 MB." : "La imagen supera 2 MB.");
        }
        if (pdf && startsWith(bytes, 0x25, 0x50, 0x44, 0x46)) {
            return "application/pdf";
        }
        if (!pdf && startsWith(bytes, 0x89, 0x50, 0x4e, 0x47)) {
            return "image/png";
        }
        if (!pdf && startsWith(bytes, 0xff, 0xd8, 0xff)) {
            return "image/jpeg";
        }
        throw new IneligibleException(pdf ? "Se requiere un PDF." : "Se requiere una imagen PNG o JPEG.");
    }

    private boolean startsWith(byte[] bytes, int... signature) {
        if (bytes.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((bytes[i] & 255) != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
