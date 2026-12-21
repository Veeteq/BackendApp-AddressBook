package com.veeteq.addressbook.bootstrap;

import com.veeteq.addressbook.model.*;
import com.veeteq.addressbook.repository.ContactRepository;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@Component
@Profile(value = {"default", "test"})
public class AddressBookLoader implements ApplicationRunner {

    private final ContactRepository contactRepository;
    private final RandomStringUtils randomStringUtils;

    public AddressBookLoader(ContactRepository contactRepository) {
        this.contactRepository = contactRepository;
        this.randomStringUtils = new RandomStringUtils();
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        var contactPerson = loadPerson();
        System.out.println("Person loaded with id: " + contactPerson.getId());

        var contactCompany = loadCompany();
        System.out.println("Company loaded with id: " + contactCompany.getId());

        var contactEmployee = loadEmployee();
        System.out.println("Employee loaded with id: " + contactEmployee.getId());
    }

    private Contact loadPerson() {
        var person = new Person();
        person.setId(getRandomLong());
        person.setFirstName(getRandomString(20));
        person.setLastName(getRandomString(20));
        person.setDisplayName(getRandomString(30));
        person.setBankAccountNumber(getRandomString(26));
        person.setAddress(new Address()
                        .setCity(getRandomString(10))
                        .setPostcode(getRandomString(10))
                        .setStreet(getRandomString(15))
                        .setCountry(getRandomString(10)));
        person.setTags(Set.of("tag1", "tag2"));

        var saved = contactRepository.save(person);
        return saved;
    }

    private Company loadCompany() {
        var company = new Company();
        company.setId(getRandomLong());
        company.setName(getRandomString(20));
        company.setDisplayName(getRandomString(20));
        company.setBankAccountNumber(getRandomString(26));
        company.setTaxId(getRandomString(12));
        company.setAddress(new Address()
                .setCity(getRandomString(10))
                .setPostcode(getRandomString(10))
                .setStreet(getRandomString(15))
                .setCountry(getRandomString(10)));
        company.setTags(Set.of("tag3", "tag4"));
        var saved = contactRepository.save(company);
        return saved;
    }

    private Employee loadEmployee() {
        var employee = new Employee();
        employee.setId(getRandomLong());
        employee.setFirstName(getRandomString(20));
        employee.setLastName(getRandomString(20));
        employee.setBankAccountNumber(getRandomString(26));
        employee.setJob(getRandomString(15));
        employee.setSalary(getRandomDouble());
        employee.setAddress(new Address()
                .setCity(getRandomString(10))
                .setPostcode(getRandomString(10))
                .setStreet(getRandomString(15))
                .setCountry(getRandomString(10)));
        employee.setTags(Set.of("tag2", "tag4"));
        var saved = contactRepository.save(employee);
        return saved;
    }

    private String getRandomString(int length) {
        return randomStringUtils.nextAlphabetic(length);
    }

    private static Long getRandomLong() {
        return new Random().nextLong(0,Short.MAX_VALUE);
    }

    private static BigDecimal getRandomDouble() {
        var val = new Random().nextDouble(0, Short.MAX_VALUE);
        return BigDecimal.valueOf(val);
    }

}
