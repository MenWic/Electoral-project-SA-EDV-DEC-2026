package gt.edu.cunoc.electoral.results.infrastructure.pdf;

import gt.edu.cunoc.electoral.results.domain.ElectionResults;
import gt.edu.cunoc.electoral.results.domain.ScopeResult;
import gt.edu.cunoc.electoral.results.usecases.exportfinalresults.core.port.out.IResultsPdfRenderer;
import java.io.ByteArrayOutputStream;
import java.util.List;
import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

// Resultados definitivos en PDF con OpenPDF: una tabla por cargo y ámbito, con votos y porcentajes
@Component
class OpenPdfResultsRenderer implements IResultsPdfRenderer {
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font HEADING = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
    private static final Font TEXT = FontFactory.getFont(FontFactory.HELVETICA, 10);

    @Override
    public byte[] render(String electionCode, String electionName, ElectionResults results) {
        var output = new ByteArrayOutputStream();
        var document = new Document(PageSize.LETTER);
        PdfWriter.getInstance(document, output);
        document.open();
        document.add(new Paragraph("Resultados definitivos · " + electionName + " (" + electionCode + ")", TITLE));
        section(document, "Presidencia · nacional", List.of(results.presidencyNational()));
        section(document, "Presidencia · por departamento", results.presidencyByDepartment());
        section(document, "Presidencia · por municipio", results.presidencyByMunicipality());
        section(document, "Alcaldía · por municipio", results.mayorByMunicipality());
        document.close();
        return output.toByteArray();
    }

    private static void section(Document document, String title, List<ScopeResult> scopes) {
        document.add(new Paragraph(" "));
        document.add(new Paragraph(title, HEADING));
        for (ScopeResult scope : scopes) {
            String scopeTitle = "Ámbito " + scope.scopeCode() + " · papeletas: " + scope.totalBallots();
            document.add(new Paragraph(scopeTitle, TEXT));
            var table = new PdfPTable(4);
            table.setWidthPercentage(100);
            List.of("Candidatura", "Partido", "Votos", "%")
                    .forEach(header -> table.addCell(new Paragraph(header, HEADING)));
            for (ScopeResult.OptionResult option : scope.options()) {
                row(table, option.candidateNames(), option.partyAcronym(), option.votes(),
                        option.percentage().toPlainString());
            }
            row(table, "En blanco", "", scope.blankVotes(), scope.blankPercentage().toPlainString());
            document.add(table);
        }
    }

    private static void row(PdfPTable table, String candidate, String party, long votes, String percentage) {
        table.addCell(new Paragraph(candidate, TEXT));
        table.addCell(new Paragraph(party, TEXT));
        table.addCell(new Paragraph(String.valueOf(votes), TEXT));
        table.addCell(new Paragraph(percentage, TEXT));
    }
}
