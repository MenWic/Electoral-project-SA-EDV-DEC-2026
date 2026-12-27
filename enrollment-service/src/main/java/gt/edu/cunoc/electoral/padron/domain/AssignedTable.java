package gt.edu.cunoc.electoral.padron.domain;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;

// Mesa que reservó electoral-api, con los datos de su centro: el padrón los conserva para no volver a preguntar
public record AssignedTable(Long tableId, String tableCode, String centerCode, String centerName,
        String centerAddress, String departmentCode, MunicipalityCode municipalityCode) {
}
