package com.veeteq.addressbook.integration.postcode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Tag("external")
public class PostalCodeClientIT {
    private static final Logger LOGGER = LoggerFactory.getLogger(PostalCodeClientIT.class);

    @Autowired
    private PostalCodeClient postalCodeClient;

    @Test
    void shouldFetchPostalCodeData() {
        var result = postalCodeClient.search("51-354");
        assertThat(result)
                .isNotNull()
                .isNotEmpty()
                .allSatisfy(entry -> {
                    assertThat(entry.postalCode()).isEqualTo("51-354");
                    assertThat(entry.city()).isNotBlank();
                });
        LOGGER.info("Retrieved {} postal code entries", result.size());
    }
}