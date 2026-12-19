package com.frankholdings.documentbuilder.offerletter;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcOfferReferenceCounter implements OfferReferenceCounter {
    private static final String NEXT_NUMBER_SQL = """
            INSERT INTO offer_reference_counters (company_code, calendar_year, last_number)
            VALUES (?, ?, 1)
            ON CONFLICT (company_code, calendar_year)
            DO UPDATE SET last_number = offer_reference_counters.last_number + 1
            RETURNING last_number
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcOfferReferenceCounter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public long nextNumber(OfferLetterCompany company, int year) {
        Long number = jdbcTemplate.queryForObject(NEXT_NUMBER_SQL, Long.class, company.name(), year);
        if (number == null) throw new IllegalStateException("Offer reference counter returned no value.");
        return number;
    }
}
