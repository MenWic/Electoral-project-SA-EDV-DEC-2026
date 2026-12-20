package gt.edu.cunoc.electoral.civilregistry.core.moduleapi;

import java.util.List;
import java.util.Optional;

// Catálogo territorial de RENAP, guardado en memoria con vencimiento. Si RENAP falla y no hay copia
// vigente lanza RegistryUnavailableException.
public interface ITerritoryCatalog {
    List<Department> departments();

    List<Municipality> municipalitiesOf(String departmentCode);

    Optional<Municipality> findMunicipality(String municipalityCode);
}
