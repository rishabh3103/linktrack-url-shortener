package com.linktrack.linktrack.exception;

import com.linktrack.linktrack.security.CustomUserDetailsService;
import com.linktrack.linktrack.security.JwtService;
import com.linktrack.linktrack.security.SessionActivityService;
import com.linktrack.linktrack.security.TokenRevocationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.DummyController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.DummyController.class})
@ActiveProfiles("test")
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private TokenRevocationService tokenRevocationService;

    @MockitoBean
    private SessionActivityService sessionActivityService;

    @RestController
    @RequestMapping("/test-errors")
    static class DummyController {

        record Payload(@NotBlank(message = "Code must not be blank") String code) {}

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Short URL not found");
        }

        @GetMapping("/duplicate")
        void duplicate() {
            throw new DuplicateResourceException("Alias already in use");
        }

        @GetMapping("/gone")
        void gone() {
            throw new LinkUnavailableException("This short link has expired");
        }

        @GetMapping("/forbidden")
        void forbidden() {
            throw new ForbiddenActionException("Access denied to link");
        }

        @GetMapping("/rate-limit")
        void rateLimit() {
            throw new RateLimitExceededException("Too many requests");
        }

        @GetMapping("/type-mismatch")
        void typeMismatch(@RequestParam Long id) {
        }

        @PostMapping("/validate")
        void validate(@Valid @RequestBody Payload payload) {
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("Sensitive internal database detail");
        }
    }

    @Test
    void shouldReturnStandardizedNotFoundError() throws Exception {
        mockMvc.perform(get("/test-errors/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Short URL not found"))
                .andExpect(jsonPath("$.path").value("/test-errors/not-found"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldReturnConflictAndGoneAndForbiddenAndRateLimitErrors() throws Exception {
        mockMvc.perform(get("/test-errors/duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(get("/test-errors/gone"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.status").value(410));

        mockMvc.perform(get("/test-errors/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/test-errors/rate-limit"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void shouldReturnValidationErrorsMapForInvalidBody() throws Exception {
        mockMvc.perform(post("/test-errors/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.code").value("Code must not be blank"));
    }

    @Test
    void shouldReturnSafeErrorForMalformedJsonTypeMismatchAndUnexpectedException() throws Exception {
        mockMvc.perform(post("/test-errors/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or unreadable request body"));

        mockMvc.perform(get("/test-errors/type-mismatch").param("id", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"));

        mockMvc.perform(get("/test-errors/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }
}
