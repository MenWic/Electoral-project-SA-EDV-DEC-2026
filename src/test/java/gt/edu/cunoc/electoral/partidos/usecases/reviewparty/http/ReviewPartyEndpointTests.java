package gt.edu.cunoc.electoral.partidos.usecases.reviewparty.http;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.partidos.usecases.reviewparty.core.ReviewPartyUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Comprueba la autenticación, el rol y el formato antes de revisar.
@EnableConfigurationProperties(SecurityProperties.class)
@WebMvcTest(controllers = ReviewPartyEndpoint.class, includeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX, pattern = "gt[.]edu[.]cunoc[.]electoral[.]shared[.]security[.]SecurityConfig"))
class ReviewPartyEndpointTests {
    private static final String URL = "/api/v1/parties/1/reviews";
    private static final String VALID = """
            {"decision":"APPROVE"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReviewPartyUseCase useCase;

    @Test
    void requiresToken() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requiresReviewer() throws Exception {
        mvc.perform(post(URL).with(TestTokens.admin(1)).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isForbidden());
    }

    @Test
    void requiresDecision() throws Exception {
        mvc.perform(post(URL).with(TestTokens.reviewer(2)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
