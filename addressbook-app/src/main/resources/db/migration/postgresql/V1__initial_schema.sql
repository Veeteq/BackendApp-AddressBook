-- ============================================================
-- Address Book - PostgreSQL Initial Schema
-- Flyway Migration: V1
-- ============================================================

-- Contacts
CREATE TABLE contacts (
    cont_id bigint NOT NULL,
    type_tx character varying(10),
    cont_name_tx character varying(100),
    cont_firs_name_tx character varying(20),
    cont_last_name_tx character varying(20),
    cont_disp_name_tx character varying(100),
    cont_iban_tx character varying(26),
    cont_txid_tx character varying(12),
    cont_job_tx character varying(100),
    cont_slry_nm numeric(10,2),
    addr_stre_tx character varying(100),
    addr_post_tx character varying(10),
    addr_city_tx character varying(100),
    addr_cntr_tx character varying(50),
    crea_dt timestamp without time zone,
    updt_dt timestamp without time zone,
    vers_nm integer,
    CONSTRAINT cont_pk PRIMARY KEY (cont_id)
);

-- Contact tags
CREATE TABLE contact_tags (
    cont_id bigint NOT NULL,
    ctag_tx character varying(25),
    CONSTRAINT contact_tags_fk FOREIGN KEY (cont_id) REFERENCES contacts(cont_id)
);

-- Index supporting tag lookups
CREATE INDEX contact_tags_idx ON contact_tags (cont_id);

-- Contact identifier sequence
CREATE SEQUENCE contacts_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
