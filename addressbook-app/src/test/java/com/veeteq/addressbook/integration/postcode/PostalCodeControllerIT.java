package com.veeteq.addressbook.integration.postcode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostalCodeControllerIT.TestConfig.class)
public class PostalCodeControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        server.reset();
    }

    @Test
    void shouldReturnPostalCodeDetails() throws Exception {
        server.expect(requestTo("http://localhost:9999/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [
                          {
                            "kod": "53-024",
                            "miejscowosc": "Wrocław",
                            "ulica": "Karkonoska"
                          },
                          {
                            "kod": "53-024",
                            "miejscowosc": "Wrocław",
                            "ulica": "Zwycięska"
                          }
                        ]
                        """, MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").value("53-024"))
                .andExpect(jsonPath("$.cities[0].name").value("Wrocław"))
                .andExpect(jsonPath("$.cities[0].streets[0]").value("Karkonoska"))
                .andExpect(jsonPath("$.cities[0].streets[1]").value("Zwycięska"));
        server.verify();
    }

    @Test
    void shouldReturnEmptyCitiesWhenProviderReturnsNotFound() throws Exception {
        server.expect(requestTo("http://localhost:9999/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.postalCode").value("53-024"))
                .andExpect(jsonPath("$.cities").isArray())
                .andExpect(jsonPath("$.cities").isEmpty());
        server.verify();
    }

    @Test
    void shouldReturnBadGatewayWhenProviderReturnsInternalServerError() throws Exception {
        server.expect(requestTo("http://localhost:9999/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.code").value("POSTAL_CODE_PROVIDER_ERROR"));
        server.verify();
    }

    @Test
    void shouldReturnServiceUnavailableWhenProviderIsRateLimited() throws Exception {
        server.expect(requestTo("http://localhost:9999/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.code").value("POSTAL_CODE_RATE_LIMITED"));
        server.verify();
    }

    @Test
    void shouldReturnGatewayTimeoutWhenProviderTimesOut() throws Exception {
        server.expect(requestTo("http://localhost:9999/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(request -> {
                    throw new SocketTimeoutException("Read timed out");
                });

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(504))
                .andExpect(jsonPath("$.code").value("POSTAL_CODE_TIMEOUT"))
                .andExpect(content().string(not(containsString("Read timed out"))));
        server.verify();
    }

    @Test
    void shouldGroupSortAndDeduplicatePostalCodeResults() throws Exception {
        server.expect(requestTo("http://localhost:9999/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                    [
                      {
                        "kod": "53-024",
                        "miejscowosc": "Wrocław",
                        "ulica": "Zwycięska"
                      },
                      {
                        "kod": "53-024",
                        "miejscowosc": "Wrocław",
                        "ulica": "Karkonoska"
                      },
                      {
                        "kod": "53-024",
                        "miejscowosc": "Wrocław",
                        "ulica": "Karkonoska"
                      },
                      {
                        "kod": "53-024",
                        "miejscowosc": "Bielany Wrocławskie",
                        "ulica": "Wrocławska"
                      }
                    ]
                    """, MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").value("53-024"))
                .andExpect(jsonPath("$.cities.length()").value(2))
                .andExpect(jsonPath("$.cities[0].name").value("Bielany Wrocławskie"))
                .andExpect(jsonPath("$.cities[1].name").value("Wrocław"))
                .andExpect(jsonPath("$.cities[1].streets.length()").value(2))
                .andExpect(jsonPath("$.cities[1].streets[0]").value("Karkonoska"))
                .andExpect(jsonPath("$.cities[1].streets[1]").value("Zwycięska"));
        server.verify();
    }

    @Test
    void shouldReturnEmptyCitiesWhenProviderReturnsEmptyArray() throws Exception {
        server.expect(requestTo("http://localhost:9999/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.postalCode").value("53-024"))
                .andExpect(jsonPath("$.cities").isArray())
                .andExpect(jsonPath("$.cities").isEmpty());
        server.verify();
    }

    @Test
    void shouldHandleCitiesWithMissingStreetNames() throws Exception {
        server.expect(requestTo("http://localhost:9999/53-024"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                    [
                      {
                        "kod": "53-024",
                        "miejscowosc": "Wrocław",
                        "ulica": null
                      },
                      {
                        "kod": "53-024",
                        "miejscowosc": "Wrocław",
                        "ulica": ""
                      },
                      {
                        "kod": "53-024",
                        "miejscowosc": "Bielany Wrocławskie",
                        "ulica": "Wrocławska"
                      }
                    ]
                    """, MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/postal-codes/53-024"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").value("53-024"))
                .andExpect(jsonPath("$.cities.length()").value(2))
                .andExpect(jsonPath("$.cities[0].name").value("Bielany Wrocławskie"))
                .andExpect(jsonPath("$.cities[0].streets[0]").value("Wrocławska"))
                .andExpect(jsonPath("$.cities[1].name").value("Wrocław"))
                .andExpect(jsonPath("$.cities[1].streets").isArray())
                .andExpect(jsonPath("$.cities[1].streets").isEmpty());
        server.verify();
    }

    @TestConfiguration
    static class TestConfig {

        @Bean
        @Primary
        PostalCodeClient postalCodeClient(@Qualifier("mockPostalCodeRestClient") RestClient restClient) {
            return new PostalCodeClient(restClient);
        }

        @Bean
        RestClient mockPostalCodeRestClient(MockRestServiceServerHolder holder) {
            return holder.restClient();
        }

        @Bean
        MockRestServiceServerHolder mockRestServiceServerHolder() {
            RestClient.Builder builder = RestClient.builder()
                    .baseUrl("http://localhost:9999");
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            return new MockRestServiceServerHolder(builder.build(), server);
        }

        @Bean
        MockRestServiceServer mockRestServiceServer(MockRestServiceServerHolder holder) {
            return holder.server();
        }
    }

    record MockRestServiceServerHolder(RestClient restClient, MockRestServiceServer server) {}
}
