package com.veeteq.addressbook.exception;

public class ContactConstraintException extends RuntimeException {

    public ContactConstraintException(Long id) {
        super("Contact " + id + " is referenced by existing documents and cannot be deleted");
    }
}
