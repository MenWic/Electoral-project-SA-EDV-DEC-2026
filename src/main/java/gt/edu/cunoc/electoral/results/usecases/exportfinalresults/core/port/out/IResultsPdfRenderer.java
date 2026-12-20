package gt.edu.cunoc.electoral.results.usecases.exportfinalresults.core.port.out;

import gt.edu.cunoc.electoral.results.domain.ElectionResults;

public interface IResultsPdfRenderer {
    byte[] render(String electionCode, String electionName, ElectionResults results);
}
