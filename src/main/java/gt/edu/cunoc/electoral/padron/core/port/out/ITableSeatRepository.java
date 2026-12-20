package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.domain.TableSeat;
import java.util.List;

public interface ITableSeatRepository {

    boolean existsFor(Long electionId);

    // Idempotente: una mesa ya copiada no se vuelve a insertar (ON CONFLICT DO NOTHING).
    void insertMissing(List<TableSeat> seats);

    boolean existsIn(Long electionId, String municipalityCode);

    // Mesas del municipio con lugares libres: más libres primero y, a igualdad, por código de centro y mesa (D9).
    List<TableSeat> withRoomIn(Long electionId, String municipalityCode);

    // UPDATE condicional: true si ocupó un lugar sin exceder la capacidad.
    boolean occupy(Long seatId);
}
