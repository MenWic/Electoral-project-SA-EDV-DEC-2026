package gt.edu.cunoc.electoral.elections.core.moduleapi;

// Operaciones de otros módulos que dependen de la fase y del calendario de la elección.
public enum ElectionOperation {
    REGISTER_PARTY("inscribir o corregir partidos"),
    REGISTER_CANDIDACY("inscribir o corregir candidaturas"),
    REVIEW_REQUEST("revisar solicitudes"),
    MANAGE_STRUCTURE("modificar centros y mesas"),
    ENROLL("empadronarse"),
    CAST_VOTE("votar"),
    VIEW_PARTICIPATION("consultar la participación"),
    VIEW_RESULTS("consultar resultados"),
    EXPORT_FINAL_RESULTS("exportar los resultados definitivos");

    private final String description;

    ElectionOperation(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
