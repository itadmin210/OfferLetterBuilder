# Milestone 4 — Validation and First Release

## Objective
Verify that HR can reliably generate offer letters and prepare the feature for initial use.

## Test scenarios
1. Generate an offer letter for Frank Foods using its approved template.
2. Generate an offer letter for Frank Legacy General Trading using its approved template.
3. Attempt generation with each required field missing.
4. Enter optional fields as blank.
5. Enter long employee names and long job titles.
6. Enter values containing punctuation and non-English characters if these are expected in the source templates.
7. Confirm conditional wording appears only when its condition is met.
8. Confirm the PDF page count, margins, line wrapping, tables and signature area.
9. Confirm the selected company's template cannot be used for the other company unless explicitly configured for both.
10. Confirm a user without permission cannot generate or view restricted letters.
11. Edit or replace a template and confirm previously generated documents remain unchanged.
12. Confirm generated output can be downloaded and opened.

## Release checklist
- [ ] Both company templates have been supplied and reviewed, or unsupported company template is clearly marked as pending.
- [ ] HR field labels and required/optional rules are approved.
- [ ] Sample letters are reviewed by the user/HR.
- [ ] PDF output is checked on screen and in print layout.
- [ ] Access control is tested.
- [ ] Database migrations apply cleanly.
- [ ] Backend tests pass.
- [ ] Frontend build and tests pass.
- [ ] No secrets or employee personal data are committed to source control.
- [ ] Setup and run instructions are documented.

## Not a release blocker for this first version
Unless the user explicitly requires them, defer:
- E-signature.
- Email delivery to candidates.
- Approval chains.
- Bulk offer-letter generation.
- Payroll or HRMS integration.
- Invoice and other document types.

## Deliverable
A tested first release of the offer-letter generator and a short handover note explaining how HR uses it and how templates are updated.
