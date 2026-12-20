package gt.edu.cunoc.electoral.civilregistry.core.moduleapi;

import java.time.LocalDate;

// Lo que civilregistry publica de un ciudadano de RENAP, ya traducido a nuestro modelo.
public record CitizenRecord(String cui, String firstNames, String lastNames, LocalDate birthDate,
        String departmentCode, String municipalityCode, boolean enabled) {
}
