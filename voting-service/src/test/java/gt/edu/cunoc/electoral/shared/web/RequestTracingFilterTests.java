package gt.edu.cunoc.electoral.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(OutputCaptureExtension.class)
class RequestTracingFilterTests {
    @Test
    void votingLeavesNoLineInTheAccessLog(CapturedOutput output) throws Exception {
        filter("POST", "/api/v1/elections/GT-2026/votes");
        filter("GET", "/api/v1/elections/GT-2026");

        assertThat(output).contains("GET /api/v1/elections/GT-2026 200").doesNotContain("/votes");
    }

    private static void filter(String method, String path) throws Exception {
        new RequestTracingFilter().doFilter(new MockHttpServletRequest(method, path), new MockHttpServletResponse(),
                (request, response) -> {});
    }
}
