package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.partidos.core.exception.IneligibleException;
import gt.edu.cunoc.electoral.shared.errors.PayloadTooLargeException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Pruebas de las reglas del dominio.
class FileKindTests {
    @Test
    void acceptsExactLimitsAndRejectsOneExtraByte() {
        byte[] png = Arrays.copyOf(new byte[]{-119, 80, 78, 71}, 2097152);
        byte[] pdf = Arrays.copyOf("%PDF".getBytes(StandardCharsets.US_ASCII), 5242880);
        assertEquals("image/png", FileKind.LOGO.detect(png));
        assertEquals("image/jpeg", FileKind.PHOTO.detect(new byte[]{-1, -40, -1}));
        assertEquals("application/pdf", FileKind.LEGAL_DOCUMENT.detect(pdf));
        assertThrows(PayloadTooLargeException.class, () -> FileKind.LOGO.detect(Arrays.copyOf(png, png.length + 1)));
        assertThrows(PayloadTooLargeException.class,
                () -> FileKind.LEGAL_DOCUMENT.detect(Arrays.copyOf(pdf, pdf.length + 1)));
        assertThrows(IneligibleException.class, () -> FileKind.PHOTO.detect(Arrays.copyOf(pdf, 4)));
        assertThrows(IneligibleException.class, () -> FileKind.LEGAL_DOCUMENT.detect(png));
        assertThrows(IneligibleException.class, () -> FileKind.LOGO.detect(new byte[0]));
    }
}
