package com.veeteq.addressbook.integration.postcode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

public class PostalCodeClientTest {

    private PostalCodeClient client;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new PostalCodeClient(builder.build());
    }

    @Test
    void shouldClassifySocketTimeout() {

        var restClient = mock(RestClient.class);
        RestClient.RequestHeadersUriSpec<?> requestSpec = mock(RestClient.RequestHeadersUriSpec.class);

        doReturn(requestSpec)
                .when(restClient)
                .get();

        doReturn(requestSpec)
                .when(requestSpec)
                .uri(anyString(), any(Object[].class));

        doReturn(requestSpec)
                .when(requestSpec)
                .accept(any(MediaType[].class));

        when(requestSpec.retrieve()).thenThrow(new ResourceAccessException("Read timed out", new SocketTimeoutException("Read timed out")));

        var mockClient = new PostalCodeClient(restClient);
        assertThatThrownBy(() -> mockClient.search("53-024"))
                .isInstanceOfSatisfying(
                        PostalCodeIntegrationException.class,
                        exception -> {
                            assertThat(exception.getCode()).isEqualTo("POSTAL_CODE_TIMEOUT");
                            assertThat(exception.getCause()).isInstanceOf(ResourceAccessException.class);
                        });
    }

    @Test
    void shouldReturnEmptyArrayWhenProviderReturnsNotFound() {
        server.expect(requestTo("http://localhost/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        var result = client.search("53-024");

        assertThat(result).isEmpty();
        server.verify();
    }

    @Test
    void shouldClassifyProviderInternalServerError() {
        server.expect(requestTo("http://localhost/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> client.search("53-024"))
                .isInstanceOfSatisfying(
                        PostalCodeIntegrationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("POSTAL_CODE_PROVIDER_ERROR"));
        server.verify();
    }

    @Test
    void shouldClassifyRateLimitWithRetryAfterHeader() {
        server.expect(requestTo("http://localhost/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .header(HttpHeaders.RETRY_AFTER, "60"));

        assertThatThrownBy(() -> client.search("53-024"))
                .isInstanceOfSatisfying(
                        PostalCodeIntegrationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("POSTAL_CODE_RATE_LIMITED"));
        server.verify();
    }
}
