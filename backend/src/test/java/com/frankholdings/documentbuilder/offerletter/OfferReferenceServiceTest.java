package com.frankholdings.documentbuilder.offerletter;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfferReferenceServiceTest {
    @Test
    void maintainsSeparateSequentialCompanyCounters() {
        var counter = new InMemoryCounter();
        var service = service(counter, "2026-12-17T10:00:00Z");

        assertEquals("FLGT/OL/2026/0001", service.nextReference(OfferLetterCompany.FLGT));
        assertEquals("FLGT/OL/2026/0002", service.nextReference(OfferLetterCompany.FLGT));
        assertEquals("TFLF/HR/OL/2026/0001", service.nextReference(OfferLetterCompany.FRANK_FOODS));
        assertEquals("TFLF/HR/OL/2026/0002", service.nextReference(OfferLetterCompany.FRANK_FOODS));
    }

    @Test
    void startsNewSequenceForEachCalendarYear() {
        var counter = new InMemoryCounter();
        assertEquals("FLGT/OL/2026/0001", service(counter, "2026-12-31T19:59:59Z").nextReference(OfferLetterCompany.FLGT));
        assertEquals("FLGT/OL/2027/0001", service(counter, "2026-12-31T20:00:00Z").nextReference(OfferLetterCompany.FLGT));
        assertEquals("FLGT/OL/2027/0002", service(counter, "2026-12-31T20:00:00Z").nextReference(OfferLetterCompany.FLGT));
    }

    @Test
    void allocatesUniqueNumbersUnderConcurrentRequests() throws Exception {
        var counter = new InMemoryCounter();
        var service = service(counter, "2026-12-17T10:00:00Z");
        int requests = 300;
        var references = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
        var executor = Executors.newFixedThreadPool(12);
        var tasks = new ArrayList<java.util.concurrent.Future<?>>();
        for (int i = 0; i < requests; i++) {
            tasks.add(executor.submit(() -> references.add(service.nextReference(OfferLetterCompany.FLGT))));
        }
        for (var task : tasks) task.get(10, TimeUnit.SECONDS);
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(requests, references.size());
        assertTrue(references.contains("FLGT/OL/2026/0001"));
        assertTrue(references.contains("FLGT/OL/2026/0300"));
    }

    private static OfferReferenceService service(InMemoryCounter counter, String instant) {
        return new OfferReferenceService(counter,
                Clock.fixed(Instant.parse(instant), ZoneId.of("Asia/Dubai")));
    }

    private static final class InMemoryCounter implements OfferReferenceCounter {
        private final Map<String, AtomicLong> counters = new HashMap<>();

        @Override
        public long nextNumber(OfferLetterCompany company, int year) {
            String key = company.name() + ":" + year;
            return counters.computeIfAbsent(key, ignored -> new AtomicLong()).incrementAndGet();
        }
    }
}
