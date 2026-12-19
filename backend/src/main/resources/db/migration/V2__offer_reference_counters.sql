CREATE TABLE offer_reference_counters (
    company_code VARCHAR(32) NOT NULL,
    calendar_year INTEGER NOT NULL,
    last_number BIGINT NOT NULL,
    CONSTRAINT pk_offer_reference_counters PRIMARY KEY (company_code, calendar_year),
    CONSTRAINT ck_offer_reference_counters_positive CHECK (last_number > 0)
);
