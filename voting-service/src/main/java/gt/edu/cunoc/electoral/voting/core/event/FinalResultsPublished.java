package gt.edu.cunoc.electoral.voting.core.event;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;

// Los resultados definitivos ya son públicos: electoral-api lleva la elección a PUBLICADA. No lleva conteos
public record FinalResultsPublished(Long electionId) implements OutgoingEvent {
    @Override
    public String type() {
        return "ResultadosDefinitivosPublicados";
    }
}
