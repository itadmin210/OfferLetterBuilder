package com.frankholdings.documentbuilder.offerletter;

public enum OfferLetterCompany {
    FLGT("FLGT/OL"),
    FRANK_FOODS("TFLF/HR/OL");

    private final String referencePrefix;

    OfferLetterCompany(String referencePrefix) {
        this.referencePrefix = referencePrefix;
    }

    public String referencePrefix() {
        return referencePrefix;
    }
}
