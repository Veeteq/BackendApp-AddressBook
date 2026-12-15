package com.veeteq.addressbook.integration.postcode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

public class PostalCodeServiceTest {

    private PostalCodeClient client;
    private PostalCodeService service;

    @BeforeEach
    void setUp() {
        client = mock(PostalCodeClient.class);
        service = new PostalCodeServiceImpl(client);
    }

    @Test
    void shouldGroupCitiesAndRemoveDuplicateStreets() {

        when(client.search("53-024")).thenReturn(List.of(
                new PostalCodeEntry("53-024", "Wrocław", "Karkonoska"),
                new PostalCodeEntry("53-024", "Wrocław", "Karkonoska"),
                new PostalCodeEntry("53-024", "Wrocław", "Zwycięska"),
                new PostalCodeEntry("53-024", "Warszawa", "Marszałkowska")
        ));

        var result = service.searchByPostalCode("53-024");

        assertThat(result.getPostalCode()).isEqualTo("53-024");
        assertThat(result.getCities()).hasSize(2);

        var wroclaw = result.getCities().stream()
                .filter(city -> city.getName().equals("Wrocław"))
                .findFirst()
                .orElseThrow();

        assertThat(wroclaw.getStreets())
                .containsExactly("Karkonoska", "Zwycięska");

        verify(client).search("53-024");
    }

    @Test
    void shouldReturnEmptyCitiesWhenNoResultsFound() {

        when(client.search("00-000")).thenReturn(List.of());

        var result = service.searchByPostalCode("00-000");

        assertThat(result.getPostalCode()).isEqualTo("00-000");
        assertThat(result.getCities()).isEmpty();
    }

}
