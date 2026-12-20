package gt.edu.cunoc.electoral.elections.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ITerritoryCatalog;
import gt.edu.cunoc.electoral.elections.core.exception.UnknownTerritoryException;
import org.springframework.stereotype.Component;

// El municipio de un centro debe existir en RENAP y pertenecer al departamento indicado.
// Consulta el catálogo: se llama antes de abrir la transacción.
@Component
public class TerritoryVerifier {
    private final ITerritoryCatalog territories;

    TerritoryVerifier(ITerritoryCatalog territories) {
        this.territories = territories;
    }

    public void verify(String departmentCode, String municipalityCode) {
        boolean belongs = territories.findMunicipality(municipalityCode)
                .map(municipality -> municipality.departmentCode().equals(departmentCode))
                .orElse(false);
        if (!belongs) {
            throw new UnknownTerritoryException();
        }
    }
}
