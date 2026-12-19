package com.frankholdings.documentbuilder.offerletter;

public interface OfferReferenceCounter {
    long nextNumber(OfferLetterCompany company, int year);
}
