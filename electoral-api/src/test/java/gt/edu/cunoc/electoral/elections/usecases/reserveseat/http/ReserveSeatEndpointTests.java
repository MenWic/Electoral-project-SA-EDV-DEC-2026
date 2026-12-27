package gt.edu.cunoc.electoral.elections.usecases.reserveseat.http;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import gt.edu.cunoc.electoral.elections.core.exception.NoSeatsAvailableException;
import gt.edu.cunoc.electoral.elections.usecases.reserveseat.core.ReserveSeatResult;
import gt.edu.cunoc.electoral.elections.usecases.reserveseat.core.ReserveSeatUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Contrato interno de la reserva: rol de servicio, formato y la mesa que recibe enrollment-service
@EnableConfigurationProperties(SecurityProperties.class)
@WebMvcTest(controllers = ReserveSeatEndpoint.class, includeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX, pattern = "gt[.]edu[.]cunoc[.]electoral[.]shared[.]security[.]SecurityConfig"))
class ReserveSeatEndpointTests {
    private static final String URL = "/internal/v1/seat-reservations/0f8fad5b-d9cb-469f-a165-70867728950e";
    private static final String VALID = """
            {"electionId":2,"municipalityCode":"0901"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReserveSeatUseCase useCase;

    @Test
    void returnsTheAssignedTable() throws Exception {
        when(useCase.execute(any())).thenReturn(new ReserveSeatResult(14L, "M-01", "C-0901-01",
                "Escuela de Occidente", "Zona 1, Quetzaltenango", "09", "0901"));

        mvc.perform(put(URL).with(TestTokens.service()).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tableId").value(14))
                .andExpect(jsonPath("$.centerName").value("Escuela de Occidente"));
    }

    @Test
    void explainsThatNoSeatsAreLeft() throws Exception {
        when(useCase.execute(any())).thenThrow(new NoSeatsAvailableException());

        mvc.perform(put(URL).with(TestTokens.service()).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value(
                        "No quedan lugares disponibles en las mesas del municipio de residencia del ciudadano."));
    }

    @Test
    void requiresToken() throws Exception {
        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUsers() throws Exception {
        mvc.perform(put(URL).with(TestTokens.admin(1)).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isForbidden());
    }

    @Test
    void requiresElectionAndFourDigitMunicipality() throws Exception {
        mvc.perform(put(URL).with(TestTokens.service()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"municipalityCode\":\"9\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2));
    }
}
