package com.veeteq.addressbook.service.jpa;

import com.veeteq.addressbook.exception.ContactConstraintException;
import com.veeteq.addressbook.exception.ContactNotFoundException;
import com.veeteq.addressbook.exception.ContactTypeChangeException;
import com.veeteq.addressbook.mapper.ContactMapper;
import com.veeteq.addressbook.model.Company;
import com.veeteq.addressbook.model.Contact;
import com.veeteq.addressbook.model.Person;
import com.veeteq.addressbook.repository.ContactRepository;
import com.veeteq.addressbook.repository.UtilityRepository;
import com.veeteq.addressbook.rest.dto.*;
import com.veeteq.addressbook.service.ContactService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.sql.SQLException;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ContactServiceJpa implements ContactService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ContactServiceJpa.class);

    private final ContactRepository contactRepository;
    private final ContactMapper contactMapper;
    private final UtilityRepository utilityRepository;

    public ContactServiceJpa(ContactRepository contactRepository, ContactMapper contactMapper, UtilityRepository utilityRepository) {
        this.contactRepository = contactRepository;
        this.contactMapper = contactMapper;
        this.utilityRepository = utilityRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ContactsResponseDto getContacts(Pageable pageable) {
        var result = contactRepository.findAll(pageable);
        var response = contactMapper.toDto(result);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ContactDto getContactById(Long id) {
        return contactRepository.findById(id)
                .map(contactMapper::toDto)
                .orElseThrow(() -> new ContactNotFoundException(id));
    }

    @Override
    @Transactional
    public ContactDto create(CreateContactRequestDto dto) {
        var entity = contactMapper.toEntity(dto);
        var id = utilityRepository.nextId();
        entity.setId(id);
        var saved = contactRepository.save(entity);
        return contactMapper.toDto(saved);
    }

    @Override
    @Transactional
    public ContactDto updateContactById(Long id, ContactRequestDto dto) {
        var contact = contactRepository.findById(id)
                .orElseThrow(() -> new ContactNotFoundException(id));
        validateType(contact, dto);
        var updated = contactMapper.updateEntity(contact, dto);
        var saved = contactRepository.save(updated);
        return contactMapper.toDto(saved);
    }

    @Override
    public void deleteContactById(Long id) {
        if (!contactRepository.existsById(id)) throw new ContactNotFoundException(id);

        try {
            contactRepository.deleteById(id);
            contactRepository.flush();
        } catch (DataIntegrityViolationException exc) {
            if (isContactReferencedByDocuments(exc)) {
                throw new ContactConstraintException(id);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContactDto> searchContacts(String searchText) {
        if (!StringUtils.hasText(searchText)) return List.of();
        var result = contactRepository.findByNameContainingIgnoreCase(searchText);
        var response = result.stream()
                .map(contactMapper::toDto)
                .collect(Collectors.toList());
        return response;
    }

    private void validateType(Contact contact, ContactRequestDto dto) {
        if (!Objects.equals(contact.getVersion(), dto.getVersion())) throw new ConcurrentModificationException("Contact has been already modified");

        if (contact instanceof Person person && dto instanceof PersonRequestDto personDto) return;
        if (contact instanceof Company company && dto instanceof CompanyRequestDto companyDto) return;
        throw new ContactTypeChangeException();
    }

    private boolean isContactReferencedByDocuments(Throwable exception) {
        var cause = exception;

        while (cause != null) {
            if (cause instanceof SQLException sqlException) {

                // PostgreSQL
                if ("23503".equals(sqlException.getSQLState()) && containsConstraintName(sqlException, "fk_documents_cprt_id")) {
                    return true;
                }

                // Oracle
                if (sqlException.getErrorCode() == 2292 && containsConstraintName(sqlException, "FK_DOCUMENTS_CPRTY_ID")) {
                    return true;
                }
            }
            cause = cause.getCause();
        }
        return false;
    }

    private boolean containsConstraintName(SQLException exception, String constraintName) {
        return exception.getMessage() != null && exception.getMessage()
                .toLowerCase(Locale.ROOT)
                .contains(constraintName.toLowerCase(Locale.ROOT));
    }
}