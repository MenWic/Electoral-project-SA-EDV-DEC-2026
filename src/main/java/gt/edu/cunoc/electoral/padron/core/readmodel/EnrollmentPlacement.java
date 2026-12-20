package gt.edu.cunoc.electoral.padron.core.readmodel;

import java.time.Instant;

// Dónde vota un ciudadano empadronado.
public record EnrollmentPlacement(String municipalityCode, String centerCode, String centerName,
        String centerAddress, String tableCode, Instant enrolledAt) {
}
