package gt.edu.cunoc.electoral.voting.usecases.exportfinalresults.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.ElectionResults;

public interface IResultsPdfRenderer {
    byte[] render(String electionCode, String electionName, ElectionResults results);
}
