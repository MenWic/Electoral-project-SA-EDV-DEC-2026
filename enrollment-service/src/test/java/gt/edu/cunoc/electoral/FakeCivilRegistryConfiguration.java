package gt.edu.cunoc.electoral;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.RegistryUnavailableException;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

// RENAP sustituido solo en pruebas. Un CUI sin registrar es un ciudadano habilitado de 0101
// nacido en 1990; una prueba registra con given(...) los casos que necesita (con CUI únicos) y el CUI
// 9999999990001 simula RENAP caído, como el simulador real
// @Primary gana sobre el adaptador real
@TestConfiguration(proxyBeanMethods = false)
public class FakeCivilRegistryConfiguration {
    public static final String UNAVAILABLE_CUI = "9999999990001";
    private static final Map<String, CitizenRecord> CITIZENS = new ConcurrentHashMap<>();

    @Bean
    @Primary
    ICitizenRegistry fakeCitizenRegistry() {
        return cui -> {
            if (UNAVAILABLE_CUI.equals(cui)) {
                throw new RegistryUnavailableException();
            }
            return Optional.of(CITIZENS.getOrDefault(cui, new CitizenRecord(cui, "Ciudadano", "De Prueba",
                    LocalDate.of(1990, 1, 1), "01", "0101", true)));
        };
    }

    public static void given(CitizenRecord citizen) {
        CITIZENS.put(citizen.cui(), citizen);
    }
}
