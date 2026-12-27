package gt.edu.cunoc.electoral.civilregistry.infrastructure.renap;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.RegistryUnavailableException;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

// Consulta el CUI en el cuerpo y descarta los campos ajenos al contrato electoral
@Component
@Slf4j
class RenapCitizenRegistry implements ICitizenRegistry {
    private final RenapClient client;

    RenapCitizenRegistry(RenapClient client) {
        this.client = client;
    }

    @Override
    public Optional<CitizenRecord> findByCui(String cui) {
        Page page = client.request("/v1/citizens", Map.of("cui", cui), Page.class);
        if (page.content() == null) {
            throw incomplete();
        }
        if (page.content().isEmpty()) {
            return Optional.empty();
        }
        Citizen citizen = page.content().getFirst();
        if (citizen == null || !cui.equals(citizen.cui()) || citizen.enabled() == null
                || citizen.birthDate() == null || citizen.firstNames() == null || citizen.lastNames() == null
                || citizen.departmentCode() == null || !MunicipalityCode.isValid(citizen.municipalityCode())) {
            throw incomplete();
        }
        return Optional.of(new CitizenRecord(cui, citizen.firstNames(), citizen.lastNames(), citizen.birthDate(),
                citizen.departmentCode(), citizen.municipalityCode(), citizen.enabled()));
    }

    private RegistryUnavailableException incomplete() {
        log.warn("Registro de RENAP incompleto o incoherente");
        return new RegistryUnavailableException();
    }

    private record Page(List<Citizen> content) { }

    private record Citizen(String cui, String firstNames, String lastNames, LocalDate birthDate,
            String departmentCode, String municipalityCode, Boolean enabled) { }
}
