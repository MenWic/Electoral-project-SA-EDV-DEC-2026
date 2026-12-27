package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.ResultsPublication;

// Estado de publicación de los resultados de cada elección
public interface IResultsPublicationRepository {

    // SIN_PUBLICAR mientras no se haya guardado ninguna publicación
    ResultsPublication findByElection(Long electionId);

    void save(ResultsPublication publication);
}
