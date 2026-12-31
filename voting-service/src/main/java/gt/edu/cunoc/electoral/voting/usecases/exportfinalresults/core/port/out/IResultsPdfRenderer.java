package gt.edu.cunoc.electoral.voting.usecases.exportfinalresults.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.ElectionResults;

// Genera el PDF; el caso de uso no conoce la librería
public interface IResultsPdfRenderer {
    byte[] render(String electionCode, String electionName, ElectionResults results);
}
