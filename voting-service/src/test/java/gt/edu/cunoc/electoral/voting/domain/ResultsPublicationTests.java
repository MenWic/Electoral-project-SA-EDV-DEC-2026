package gt.edu.cunoc.electoral.voting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ResultsPublicationTests {
    private final ResultsPublication publication = new ResultsPublication(7L, PublicationStatus.SIN_PUBLICAR);

    @Test
    void publishesPreliminaryResultsBeforeFinalOnes() {
        assertThatThrownBy(publication::publishFinal).isInstanceOf(InvalidPublicationException.class);

        publication.publishPreliminary();
        publication.publishFinal();

        assertThat(publication.isFinal()).isTrue();
    }

    @Test
    void publishesEachStageOnlyOnce() {
        publication.publishPreliminary();
        assertThatThrownBy(publication::publishPreliminary).isInstanceOf(InvalidPublicationException.class);

        publication.publishFinal();
        assertThatThrownBy(publication::publishFinal).isInstanceOf(InvalidPublicationException.class);
        assertThatThrownBy(publication::publishPreliminary).isInstanceOf(InvalidPublicationException.class);
    }

    @Test
    void showsResultsOnlyAfterPublishing() {
        assertThatThrownBy(publication::requirePublished).isInstanceOf(ElectionOperationNotAllowedException.class);

        publication.publishPreliminary();
        publication.requirePublished();

        assertThatThrownBy(publication::requireFinal).isInstanceOf(ElectionOperationNotAllowedException.class);
    }
}
