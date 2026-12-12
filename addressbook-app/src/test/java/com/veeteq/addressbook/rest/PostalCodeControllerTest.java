package com.veeteq.addressbook.rest;

import com.veeteq.addressbook.exception.GlobalExceptionHandler;
import com.veeteq.addressbook.integration.postcode.PostalCodeIntegrationException;
import com.veeteq.addressbook.integration.postcode.PostalCodeService;
import com.veeteq.addressbook.rest.controller.PostalCodeController;
import com.veeteq.addressbook.rest.dto.PostalCodeResponseDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.net.SocketTimeoutException;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PostalCodeController.class)
@Import(GlobalExceptionHandler.class)
public class PostalCodeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PostalCodeService postalCodeService;

    @Test
    void shouldReturnPostalCodeData() throws Exception {

        var response = new PostalCodeResponseDto()
                .postalCode("53-024")
                .cities(List.of());

        when(postalCodeService.searchByPostalCode("53-024")).thenReturn(response);

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").value("53-024"))
                .andExpect(jsonPath("$.cities").isArray())
                .andExpect(jsonPath("$.cities").isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "POSTAL_CODE_QUOTA_EXCEEDED, 503",
            "POSTAL_CODE_RATE_LIMITED, 503",
            "POSTAL_CODE_PROVIDER_CONFLICT, 502",
            "POSTAL_CODE_PROVIDER_ERROR, 502",
            "POSTAL_CODE_CONNECTION_ERROR, 502",
            "POSTAL_CODE_TIMEOUT, 504"
    })
    void shouldMapIntegrationErrorToProblemDetail(String errorCode, int errorStatus) throws Exception {
        when(postalCodeService.searchByPostalCode(eq("53-024")))
                .thenThrow(new PostalCodeIntegrationException(errorCode, "External postal code API failure", null));

        mockMvc.perform(get("/api/postal-codes/53-024")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(errorStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(errorStatus))
                .andExpect(jsonPath("$.title").value("Postal code lookup unavailable"))
                .andExpect(jsonPath("$.code").value(errorCode))
                .andExpect(jsonPath("$.instance").value("/api/postal-codes/53-024"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void shouldMapUnknownIntegrationErrorToBadGateway() throws Exception {

        when(postalCodeService.searchByPostalCode("53-024"))
                .thenThrow(new PostalCodeIntegrationException("UNKNOWN_PROVIDER_ERROR", "Unexpected provider error", null));

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.code").value("UNKNOWN_PROVIDER_ERROR"));
    }

    @Test
    void shouldMapPostalCodeTimeoutToGatewayTimeout()  throws Exception {
        var cause = new ResourceAccessException("Read timed out", new SocketTimeoutException("Read timed out"));
        var exception = new PostalCodeIntegrationException("POSTAL_CODE_TIMEOUT", "Postal code provider request timed out", cause);
        when(postalCodeService.searchByPostalCode("53-024"))
                .thenThrow(exception);
        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.code").value("POSTAL_CODE_TIMEOUT"))
                .andExpect(jsonPath("$.detail").value("The postal code provider did not respond in time."));
    }
}
