package gt.edu.cunoc.electoral;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.Department;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ITerritoryCatalog;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.Municipality;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

// RENAP sustituido solo en pruebas: territorios fijos y ciudadanos habilitados nacidos en 1990.
// @Primary gana sobre los adaptadores reales cuando existen.
@TestConfiguration(proxyBeanMethods = false)
public class FakeCivilRegistryConfiguration {
    public static final List<Municipality> MUNICIPALITIES = List.of(
            new Municipality("0101", "Guatemala", "01"),
            new Municipality("0901", "Quetzaltenango", "09"));

    @Bean
    @Primary
    ITerritoryCatalog fakeTerritoryCatalog() {
        return new ITerritoryCatalog() {
            @Override
            public List<Department> departments() {
                return List.of(new Department("01", "Guatemala"), new Department("09", "Quetzaltenango"));
            }

            @Override
            public List<Municipality> municipalitiesOf(String departmentCode) {
                return MUNICIPALITIES.stream().filter(m -> m.departmentCode().equals(departmentCode)).toList();
            }

            @Override
            public Optional<Municipality> findMunicipality(String code) {
                return MUNICIPALITIES.stream().filter(m -> m.code().equals(code)).findFirst();
            }
        };
    }

    @Bean
    @Primary
    ICitizenRegistry fakeCitizenRegistry() {
        return cui -> Optional.of(new CitizenRecord(cui, "Ciudadano", "De Prueba", LocalDate.of(1990, 1, 1),
                "01", "0101", true));
    }
}
