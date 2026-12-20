package gt.edu.cunoc.electoral.identity.usecases.login.http;

import gt.edu.cunoc.electoral.identity.core.exception.InvalidCredentialsException;
import gt.edu.cunoc.electoral.identity.usecases.login.core.LoginUseCase;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Valida el contrato HTTP público, los errores de forma y la traza.
@EnableConfigurationProperties(SecurityProperties.class)
@WebMvcTest(controllers = LoginEndpoint.class, includeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX, pattern = "gt[.]edu[.]cunoc[.]electoral[.]shared[.]security[.]SecurityConfig"))
class LoginEndpointTests {
    private static final String URL = "/api/v1/auth/login";
    private static final String VALID = """
            {"identifier":"admin","password":"clave-demo"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private LoginUseCase useCase;

    @Test
    void returnsFieldViolations() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").isNotEmpty())
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void reportsInvalidCredentials() throws Exception {
        when(useCase.execute(any())).thenThrow(new InvalidCredentialsException());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().is(401))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }
}
