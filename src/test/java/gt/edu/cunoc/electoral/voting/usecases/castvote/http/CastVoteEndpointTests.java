package gt.edu.cunoc.electoral.voting.usecases.castvote.http;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import gt.edu.cunoc.electoral.voting.usecases.castvote.core.CastVoteUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Rol, forma de las selecciones y respuesta sin rastro de la papeleta
@EnableConfigurationProperties(SecurityProperties.class)
@WebMvcTest(controllers = CastVoteEndpoint.class, includeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX, pattern = "gt[.]edu[.]cunoc[.]electoral[.]shared[.]security[.]SecurityConfig"))
class CastVoteEndpointTests {
    private static final String URL = "/api/v1/elections/GT-2027/votes";
    private static final String VALID = """
            {"selections": [{"position": "PRESIDENCIA", "optionId": 1}, {"position": "ALCALDIA", "blank": true}]}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CastVoteUseCase useCase;

    @Test
    void acceptsTheVoteWithoutBodyOrLocation() throws Exception {
        mvc.perform(post(URL).with(TestTokens.citizen(5, "3000000000005")).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(content().string(""));
    }

    @Test
    void requiresACitizen() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(URL).with(TestTokens.admin(1)).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsASelectionWithBothOptionAndBlank() throws Exception {
        mvc.perform(post(URL).with(TestTokens.citizen(5, "3000000000005")).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"selections": [{"position": "PRESIDENCIA", "optionId": 1, "blank": true}]}
                                """))
                .andExpect(status().isBadRequest());
    }
}
