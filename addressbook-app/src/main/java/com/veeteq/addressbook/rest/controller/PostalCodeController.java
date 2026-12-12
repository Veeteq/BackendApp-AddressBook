package com.veeteq.addressbook.rest.controller;

import com.veeteq.addressbook.integration.postcode.PostalCodeService;
import com.veeteq.addressbook.rest.api.PostalCodesApi;
import com.veeteq.addressbook.rest.dto.PostalCodeResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(path = "/api")
public class PostalCodeController implements PostalCodesApi {
    private final static Logger LOGGER = LoggerFactory.getLogger(PostalCodeController.class);

    private final PostalCodeService postalCodeService;

    public PostalCodeController(PostalCodeService postalCodeService) {
        this.postalCodeService = postalCodeService;
    }

    @Override
    public ResponseEntity<PostalCodeResponseDto> searchByPostalCode(String postalCode) {
        LOGGER.info("Search data for postal code: {}", postalCode);

        var response = postalCodeService.searchByPostalCode(postalCode);

        return ResponseEntity.ok(response);
    }
}
