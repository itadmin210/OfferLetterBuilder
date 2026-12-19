package com.frankholdings.documentbuilder.offerletter;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Request values for the configured FLGT and Frank Foods Factory templates. */
public record OfferLetterRequest(
        @NotNull OfferLetterCompany company,
        @NotNull LocalDate offerDate,
        @NotBlank @Size(max = 120) String employeeName,
        @NotBlank @Pattern(regexp = "Mr|Ms") String salutation,
        @NotBlank @Size(max = 80) String nationality,
        @NotBlank @Size(max = 40) String passportNumber,
        @NotBlank @Size(max = 40) String mobile,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(max = 120) String designation,
        @NotNull BigDecimal totalMonthlySalary,
        BigDecimal basicSalary,
        BigDecimal otherAllowance,
        @Size(max = 180) String totalMonthlySalaryInWords,
        String noticePeriodDays,
        @Size(max = 120) String acceptanceName,
        LocalDate acceptanceDate,
        LocalDate dateOfJoining,
        @Size(max = 120) String jobTitle,
        @Size(max = 120) String department,
        @Size(max = 120) String reportingTo,
        @Size(max = 80) String experienceLevel,
        @Size(max = 3000) String rolePurpose,
        @Size(max = 5000) String keyResponsibilities,
        @Size(max = 3000) String performanceMeasures,
        @Size(max = 3000) String requirements,
        @Size(max = 8) String salaryCurrency,
        @Size(max = 40) String salaryCurrencyName,
        BigDecimal housingAllowance,
        BigDecimal otherAllowances,
        BigDecimal revisionBasicSalary,
        BigDecimal revisionHousingAllowance,
        BigDecimal revisionOtherAllowances,
        BigDecimal revisionTotalMonthlySalary,
        @Size(max = 120) String salaryApprovalDesignation,
        String airTicketFrequencyYears,
        String probationNoticeMonths,
        String postConfirmationNoticeDays,
        LocalDate acceptanceDeadline,
        LocalDate ceoDate,
        @Size(max = 120) String employeeAcknowledgementName,
        @Size(max = 5000) String jobDescription) {
}
