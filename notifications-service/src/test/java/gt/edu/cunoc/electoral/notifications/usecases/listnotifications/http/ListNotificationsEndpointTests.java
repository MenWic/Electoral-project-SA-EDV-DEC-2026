package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.http;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.ListNotificationsUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

// Verifica el acceso administrativo y el tamaño de página
@EnableConfigurationProperties(SecurityProperties.class)
@WebMvcTest(controllers = ListNotificationsEndpoint.class, includeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX, pattern = "gt[.]edu[.]cunoc[.]electoral[.]shared[.]security[.]SecurityConfig"))
class ListNotificationsEndpointTests {
    private static final String URL = "/api/v1/notifications";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ListNotificationsUseCase useCase;

    @Test
    void allowsAdmin() throws Exception {
        mvc.perform(get(URL).with(TestTokens.admin(1))).andExpect(status().isOk());
    }

    @Test
    void requiresAuthentication() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void deniesReviewer() throws Exception {
        mvc.perform(get(URL).with(TestTokens.reviewer(2))).andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void limitsPageSize() throws Exception {
        mvc.perform(get(URL).param("size", "101").with(TestTokens.admin(1))).andExpect(status().isBadRequest());
    }
}
