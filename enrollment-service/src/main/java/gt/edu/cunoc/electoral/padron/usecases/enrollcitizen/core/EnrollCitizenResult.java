package gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core;

import gt.edu.cunoc.electoral.padron.domain.AssignedTable;

public record EnrollCitizenResult(String electionCode, String municipalityCode, String centerCode, String centerName,
        String centerAddress, String tableCode) {

    static EnrollCitizenResult of(String electionCode, AssignedTable table) {
        return new EnrollCitizenResult(electionCode, table.municipalityCode().value(), table.centerCode(),
                table.centerName(), table.centerAddress(), table.tableCode());
    }
}
