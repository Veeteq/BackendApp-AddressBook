package com.veeteq.addressbook.integration.postcode;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;

@Component
public class PostalCodeClient {

    private final RestClient restClient;

    public PostalCodeClient(@Qualifier("postalCodeRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<PostalCodeEntry> search(String postalCode) {
        try {
            PostalCodeEntry[] response = restClient.get()
                    .uri("/{postalCode}", postalCode)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(PostalCodeEntry[].class);

            return response == null ? List.of() : Arrays.asList(response);
        }  catch (HttpClientErrorException.NotFound exc) {
            return List.of();
        } catch (HttpClientErrorException exc) {
            throw mapClientError(exc);
        } catch (HttpServerErrorException exc) {
            throw new PostalCodeIntegrationException("POSTAL_CODE_PROVIDER_ERROR", "Postal code provider returned a server error", exc);
        } catch (ResourceAccessException exc) {
            if (isTimeout(exc)) throw new PostalCodeIntegrationException("POSTAL_CODE_TIMEOUT", "Postal code provider request timed out", exc);
            throw new PostalCodeIntegrationException("POSTAL_CODE_CONNECTION_ERROR", "Cannot connect to postal code provider", exc);
        }
    }

    private PostalCodeIntegrationException  mapClientError(HttpClientErrorException exc) {
        int status = exc.getStatusCode().value();
        return switch (status) {
            case 402 -> new PostalCodeIntegrationException("POSTAL_CODE_QUOTA_EXCEEDED", "Postal code provider quota exceeded", exc);
            case 409 -> new PostalCodeIntegrationException("POSTAL_CODE_PROVIDER_CONFLICT", "Postal code provider returned a conflict", exc);
            case 429 -> new PostalCodeIntegrationException("POSTAL_CODE_RATE_LIMITED", "Postal code provider rate limit exceeded", exc);
            default -> new PostalCodeIntegrationException("POSTAL_CODE_PROVIDER_ERROR", "Unexpected postal code provider response: " + status, exc);
        };
    }

    private boolean isTimeout(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof java.net.SocketTimeoutException || cause instanceof java.net.http.HttpTimeoutException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
