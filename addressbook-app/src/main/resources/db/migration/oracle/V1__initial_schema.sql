-- ============================================================
-- Address Book - Oracle Initial Schema
-- Flyway Migration: V1
-- ============================================================

-- Contacts
CREATE TABLE CONTACTS (
    CONT_ID             NUMBER NOT NULL,
    TYPE_TX             VARCHAR2(10),
    CONT_NAME_TX        VARCHAR2(100 CHAR),
    CONT_FIRS_NAME_TX   VARCHAR2(20 CHAR),
    CONT_LAST_NAME_TX   VARCHAR2(20 CHAR),
    CONT_DISP_NAME_TX   VARCHAR2(100 CHAR),
    CONT_TXID_TX        VARCHAR2(12 CHAR),
    CONT_IBAN_TX        VARCHAR2(26 CHAR),
    ADDR_STRE_TX        VARCHAR2(100 CHAR),
    ADDR_CITY_TX        VARCHAR2(100 CHAR),
    ADDR_POST_TX        VARCHAR2(10 CHAR),
    ADDR_CNTR_TX        VARCHAR2(50 CHAR),
    CREA_DT             TIMESTAMP(6),
    UPDT_DT             TIMESTAMP(6),
    VERS_NM             NUMBER(5,0),
    CONT_JOB_TX         VARCHAR2(100 CHAR),
    CONT_SLRY_NM        NUMBER(10,2),
    CONSTRAINT CONTACTS_PK PRIMARY KEY (CONT_ID)
);

-- Contact tags
CREATE TABLE CONTACT_TAGS (
    CONT_ID NUMBER NOT NULL,
    CTAG_TX VARCHAR2(25 CHAR),
    CONSTRAINT CONTACT_FK FOREIGN KEY (CONT_ID) REFERENCES CONTACTS (CONT_ID)
);

-- Index supporting contact-tag lookups
CREATE INDEX CONTACT_TAGS_IDX ON CONTACT_TAGS (CONT_ID);

-- Contact identifier sequence
CREATE SEQUENCE CONT_SEQ START WITH 1 INCREMENT BY 1 NOCACHE NOCYCLE;