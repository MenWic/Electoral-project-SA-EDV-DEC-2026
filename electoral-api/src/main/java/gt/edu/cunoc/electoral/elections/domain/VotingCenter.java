package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;

// Centro de votación de una elección; su municipio es un código de RENAP validado al crearlo o moverlo
public class VotingCenter {
    private final Long id;
    private final Long electionId;
    private final String code;
    private String name;
    private String address;
    private String departmentCode;
    private MunicipalityCode municipalityCode;

    public VotingCenter(Long id, Long electionId, String code, String name, String address,
            String departmentCode, MunicipalityCode municipalityCode) {
        this.id = id;
        this.electionId = electionId;
        this.code = code;
        this.name = name;
        this.address = address;
        this.departmentCode = departmentCode;
        this.municipalityCode = municipalityCode;
    }

    public static VotingCenter register(Long electionId, String code, String name, String address,
            String departmentCode, MunicipalityCode municipalityCode) {
        return new VotingCenter(null, electionId, Codes.normalize(code), name.strip(), address.strip(),
                departmentCode, municipalityCode);
    }

    public void describe(String newName, String newAddress, String newDepartmentCode,
            MunicipalityCode newMunicipalityCode) {
        this.name = newName.strip();
        this.address = newAddress.strip();
        this.departmentCode = newDepartmentCode;
        this.municipalityCode = newMunicipalityCode;
    }

    public boolean isIn(MunicipalityCode otherMunicipalityCode) {
        return municipalityCode.equals(otherMunicipalityCode);
    }

    public Long getId() { return id; }
    public Long getElectionId() { return electionId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getDepartmentCode() { return departmentCode; }
    public MunicipalityCode getMunicipalityCode() { return municipalityCode; }
}
