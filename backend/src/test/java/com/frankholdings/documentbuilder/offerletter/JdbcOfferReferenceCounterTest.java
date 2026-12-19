package com.frankholdings.documentbuilder.offerletter;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JdbcOfferReferenceCounterTest {
    @Test
    void usesOneAtomicDatabaseUpsertPerReference() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(anyString(), eq(Long.class), eq("FLGT"), eq(2026))).thenReturn(1L);
        var counter = new JdbcOfferReferenceCounter(jdbc);

        assertEquals(1, counter.nextNumber(OfferLetterCompany.FLGT, 2026));

        var sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForObject(sql.capture(), eq(Long.class), eq("FLGT"), eq(2026));
        assertTrue(sql.getValue().contains("ON CONFLICT (company_code, calendar_year)"));
        assertTrue(sql.getValue().contains("last_number = offer_reference_counters.last_number + 1"));
        assertTrue(sql.getValue().contains("RETURNING last_number"));
    }
}
