package com.veeteq.addressbook.integration.postcode;

import com.veeteq.addressbook.rest.dto.PostalCodeCityDto;
import com.veeteq.addressbook.rest.dto.PostalCodeResponseDto;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class PostalCodeServiceImpl implements PostalCodeService {

    private final PostalCodeClient postalCodeClient;

    public PostalCodeServiceImpl(PostalCodeClient postalCodeClient) {
        this.postalCodeClient = postalCodeClient;
    }

    @Override
    public PostalCodeResponseDto searchByPostalCode(String postalCode) {
        List<PostalCodeEntry> entries = postalCodeClient.search(postalCode);
        Map<String, List<PostalCodeEntry>> mapByCity = entries.stream()
                .filter(entry -> !StringUtils.isBlank(entry.city()))
                .collect(Collectors.groupingBy(
                        entry -> entry.city().trim(),
                        TreeMap::new,
                        Collectors.toList()
                ));
        List<PostalCodeCityDto> cities = mapByCity.entrySet().stream()
                .map(entry -> {
                    List<String> streets = entry.getValue().stream()
                            .map(PostalCodeEntry::street)
                            .filter(street -> !StringUtils.isBlank(street))
                            .map(String::trim)
                            .collect(Collectors.toCollection(TreeSet::new))
                            .stream()
                            .toList();

                    return new PostalCodeCityDto()
                            .name(entry.getKey())
                            .streets(streets);
                })
                .toList();
        return new PostalCodeResponseDto()
                .postalCode(postalCode)
                .cities(cities);
    }
}
