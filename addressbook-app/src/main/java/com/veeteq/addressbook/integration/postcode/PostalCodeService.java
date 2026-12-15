package com.veeteq.addressbook.integration.postcode;

import com.veeteq.addressbook.rest.dto.PostalCodeResponseDto;

public interface  PostalCodeService {
    PostalCodeResponseDto searchByPostalCode(String postalCode);
}
