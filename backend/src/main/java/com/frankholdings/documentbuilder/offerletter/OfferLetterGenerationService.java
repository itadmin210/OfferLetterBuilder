package com.frankholdings.documentbuilder.offerletter;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class OfferLetterGenerationService {
    private final DocxTemplateProcessor templateProcessor;
    private final PdfConverter pdfConverter;
    private final OfferReferenceService referenceService;
    private final Path outputDirectory;

    public OfferLetterGenerationService(
            DocxTemplateProcessor templateProcessor,
            PdfConverter pdfConverter,
            OfferReferenceService referenceService,
            @Value("${document-builder.generated-documents-directory:./generated-documents}") String outputDirectory) {
        this.templateProcessor = templateProcessor;
        this.pdfConverter = pdfConverter;
        this.referenceService = referenceService;
        this.outputDirectory = Path.of(outputDirectory).toAbsolutePath().normalize();
    }

    public GeneratedOfferLetter generate(OfferLetterRequest request) throws IOException {
        validateCompensation(request);

        String offerReference = referenceService.nextReference(request.company());
        UUID id = UUID.randomUUID();
        Path documentDirectory = outputDirectory.resolve(id.toString());
        Files.createDirectories(documentDirectory);
        Path docxPath = documentDirectory.resolve("offer-letter.docx");
        Path pdfPath = documentDirectory.resolve("offer-letter.pdf");
        try {
            Files.write(docxPath, templateProcessor.generate(request, offerReference));
            pdfConverter.convert(docxPath, pdfPath);
            return new GeneratedOfferLetter(id, offerReference, docxPath, pdfPath);
        } catch (IOException | RuntimeException exception) {
            Files.deleteIfExists(pdfPath);
            Files.deleteIfExists(docxPath);
            try (var files = Files.list(documentDirectory)) {
                if (files.findAny().isEmpty()) Files.deleteIfExists(documentDirectory);
            }
            throw exception;
        }
    }

    private static void validateCompensation(OfferLetterRequest request) {
        if (request.totalMonthlySalary() == null || request.totalMonthlySalary().signum() <= 0) {
            throw new IllegalArgumentException("Total monthly salary must be greater than zero.");
        }
        if (request.company() == OfferLetterCompany.FLGT) {
            requirePositive(request.basicSalary(), "Basic salary is required and must be greater than zero.");
            require(request.otherAllowance(), "Other allowance is required.");
            if (request.totalMonthlySalaryInWords() == null || request.totalMonthlySalaryInWords().isBlank()) {
                throw new IllegalArgumentException("Total monthly salary in words is required.");
            }
            if (request.noticePeriodDays() == null || !request.noticePeriodDays().matches("30|60")) {
                throw new IllegalArgumentException("FLGT notice period must be 30 or 60 days.");
            }
            if (request.basicSalary().add(request.otherAllowance()).compareTo(request.totalMonthlySalary()) != 0) {
                throw new IllegalArgumentException("Basic salary and other allowance must add up to total monthly salary.");
            }
            return;
        }

        requirePositive(request.basicSalary(), "Basic salary is required and must be greater than zero.");
        require(request.housingAllowance(), "Housing allowance is required.");
        require(request.otherAllowances(), "Other allowances are required.");
        if (request.totalMonthlySalaryInWords() == null || request.totalMonthlySalaryInWords().isBlank()) {
            throw new IllegalArgumentException("Total monthly salary in words is required.");
        }
        if (request.acceptanceDeadline() == null) {
            throw new IllegalArgumentException("Offer acceptance deadline is required for Frank Foods.");
        }
        if (request.airTicketFrequencyYears() == null || !request.airTicketFrequencyYears().matches("1|2")) {
            throw new IllegalArgumentException("Air-ticket entitlement must be every 1 or 2 years.");
        }
        if (request.probationNoticeMonths() == null || !request.probationNoticeMonths().matches("1|2")) {
            throw new IllegalArgumentException("Probation notice period must be 1 or 2 months.");
        }
        if (request.postConfirmationNoticeDays() == null || !request.postConfirmationNoticeDays().matches("30|60|90")) {
            throw new IllegalArgumentException("Post-confirmation notice period must be 30, 60, or 90 days.");
        }
        BigDecimal total = request.basicSalary().add(request.housingAllowance()).add(request.otherAllowances());
        if (total.compareTo(request.totalMonthlySalary()) != 0) {
            throw new IllegalArgumentException("Basic salary, housing allowance, and other allowances must add up to total monthly salary.");
        }
        BigDecimal[] revision = {request.revisionBasicSalary(), request.revisionHousingAllowance(),
                request.revisionOtherAllowances(), request.revisionTotalMonthlySalary()};
        long supplied = java.util.Arrays.stream(revision).filter(java.util.Objects::nonNull).count();
        if (supplied != 0 && supplied != revision.length) {
            throw new IllegalArgumentException("Enter all four revision salary amounts or leave them all blank.");
        }
        if (supplied == revision.length && revision[0].add(revision[1]).add(revision[2]).compareTo(revision[3]) != 0) {
            throw new IllegalArgumentException("Revision salary components must add up to the revision total.");
        }
    }

    private static void require(BigDecimal value, String message) {
        if (value == null || value.signum() < 0) throw new IllegalArgumentException(message);
    }

    private static void requirePositive(BigDecimal value, String message) {
        if (value == null || value.signum() <= 0) throw new IllegalArgumentException(message);
    }

    public Path find(UUID id, String format) {
        String fileName = switch (format) {
            case "docx" -> "offer-letter.docx";
            case "pdf" -> "offer-letter.pdf";
            default -> throw new IllegalArgumentException("Unsupported offer letter format.");
        };
        Path file = outputDirectory.resolve(id.toString()).resolve(fileName).normalize();
        if (!file.startsWith(outputDirectory) || !Files.isRegularFile(file)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Generated document not found.");
        }
        return file;
    }
}
