CREATE TABLE contacts (
    cont_id           BIGINT NOT NULL,
    type_tx           VARCHAR(10),

    cont_name_tx      VARCHAR(100),
    cont_firs_name_tx VARCHAR(20),
    cont_last_name_tx VARCHAR(20),
    cont_disp_name_tx VARCHAR(100),
    cont_iban_tx      VARCHAR(26),
    cont_txid_tx      VARCHAR(12),
    cont_job_tx       VARCHAR(100),
    cont_slry_nm      DECIMAL(10, 2),

    addr_stre_tx      VARCHAR(100),
    addr_post_tx      VARCHAR(10),
    addr_city_tx      VARCHAR(100),
    addr_cntr_tx      VARCHAR(50),

    crea_dt           TIMESTAMP,
    updt_dt           TIMESTAMP,
    vers_nm           INTEGER,

    CONSTRAINT cont_pk PRIMARY KEY (cont_id)
);

CREATE TABLE contact_tags (
    cont_id BIGINT NOT NULL,
    ctag_tx VARCHAR(25),

    CONSTRAINT contact_tags_fk FOREIGN KEY (cont_id) REFERENCES contacts (cont_id)
);

CREATE INDEX contact_tags_idx ON contact_tags (cont_id);

CREATE SEQUENCE contacts_seq START WITH 1 INCREMENT BY 1 CACHE 1;