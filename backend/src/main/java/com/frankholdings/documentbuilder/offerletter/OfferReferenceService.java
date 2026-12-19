package com.frankholdings.documentbuilder.offerletter;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OfferReferenceService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Dubai");

    private final OfferReferenceCounter counter;
    private final Clock clock;

    @Autowired
    public OfferReferenceService(OfferReferenceCounter counter) {
        this(counter, Clock.system(BUSINESS_ZONE));
    }

    OfferReferenceService(OfferReferenceCounter counter, Clock clock) {
        this.counter = counter;
        this.clock = clock;
    }

    public String nextReference(OfferLetterCompany company) {
        int year = LocalDate.now(clock).getYear();
        long number = counter.nextNumber(company, year);
        if (number < 1) throw new IllegalStateException("Offer reference number must be positive.");
        return "%s/%04d/%04d".formatted(company.referencePrefix(), year, number);
    }
}
