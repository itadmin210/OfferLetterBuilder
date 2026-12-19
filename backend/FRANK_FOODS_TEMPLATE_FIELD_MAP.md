# Frank Foods Factory Offer Letter Field Map

Master: `src/main/resources/templates/frank-foods-factory-master.docx`  
Original source: `Offer_Letter_ RAK FACTORY - Template.docx` (the source in Downloads remains unchanged; SHA-256 `C33D6963512F5A8874755CD137CD50A729EA0407F63DC336ABE98BE475181AB1`).

The prepared master removes the 64 yellow Word text-highlight markers from the Word XML parts. It preserves the original text runs, run styling, tables, section breaks, images, relationships, header and footer. The generator modifies an independent DOCX copy. The generated copy contains no yellow text highlighting.

## Employee and offer fields

| Request field(s) | Template location | Handling |
| --- | --- | --- |
| `offerReference` (generated) | `Ref:` line | Backend sequence format `TFLF/HR/OL/YYYY/NNNN`, independent by company and year; inserted in place of the source example reference. |
| `offerDate` | `Date:` beside reference and Appendix A heading | Formatted date appears in the offer and appendix. |
| `salutation`, `employeeName` | Private/confidential recipient line and salutation | Same title and name populate both locations. |
| `nationality`, `passportNumber`, `mobile`, `email` | Opening employee detail lines | Replaces the marked sample labels while retaining line placement. |
| `designation` | Offer subject and Position and Place of Work table | Also supplies the Appendix A job title unless `jobTitle` is provided. |
| `department`, `reportingTo`, `dateOfJoining` | Position table and matching Appendix A cells | Optional; the fixed work location and contract type remain unchanged. |
| `acceptanceName` | Employee acceptance declaration and acceptance Name row | Defaults to the employee name. Signatures and dates remain blank for manual signing. |
| `employeeAcknowledgementName` | Appendix A acknowledgement row | Defaults to the employee name. No signature is inserted. |

## Remuneration fields

| Request field(s) | Template location | Handling |
| --- | --- | --- |
| `salaryCurrency`, `salaryCurrencyName`, `totalMonthlySalary`, `totalMonthlySalaryInWords` | Gross monthly salary sentence and salary table currency headings | Currency code/name and gross amount are supplied by HR. The amount in words is provided by HR. |
| `basicSalary`, `housingAllowance`, `otherAllowances` | Initial salary column | Each amount is entered as supplied; the generator does not calculate template percentages. The three values must sum to `totalMonthlySalary`. |
| `revisionBasicSalary`, `revisionHousingAllowance`, `revisionOtherAllowances`, `revisionTotalMonthlySalary` | Revision salary column | All four values may be left blank; if any is entered, all are required and components must sum to the revision total. |

## Policy, acceptance, and Appendix A fields

| Request field(s) | Template location | Handling |
| --- | --- | --- |
| `salaryApprovalDesignation` | Salary review approval clause | Defaults to `COO / Line Manager`; HR may change the designation. |
| `airTicketFrequencyYears` | Air-ticket benefit clause | Selects every one or every two years. Defaults to one year. |
| `probationNoticeMonths` | Probation notice clause for joining another UAE employer | Selects one or two months. Defaults to one month. |
| `postConfirmationNoticeDays` | Post-confirmation termination clause | Selects 30, 60, or 90 days. Defaults to 30 days. |
| `acceptanceDeadline` | Offer acceptance deadline sentence | Required date inserted in the legal sentence. |
| `ceoDate` | CEO signature date | Optional; the date label and signature area remain for manual completion when blank. |
| `jobTitle`, `jobDescription`, `keyResponsibilities` | Appendix A table, Job Description, and Key Responsibilities and Duties sections | Job title defaults to designation. Multiline job description is inserted in template body paragraphs; each responsibility line uses the template bullet formatting. |

Place of work, company identity, employment terms, working conditions, fixed legal clauses, signature/date lines and appendix wording remain from the Frank Foods master.

## PDF rendering

The generated DOCX is converted to PDF through the existing Microsoft Word automation. The original Frank Foods template is not rewritten during generation.
