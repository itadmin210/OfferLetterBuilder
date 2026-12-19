# Milestone 2 — Offer-Letter Template Configuration

## Objective
Make the existing offer-letter documents usable as company-specific templates with clearly identified fields that HR must supply.

## Source material
The actual offer-letter files supplied by the user are authoritative. Inspect each template before defining fields or changing its wording.

Initially expected:
- Frank Legacy General Trading offer-letter template.
- Frank Foods offer-letter template, when supplied.

Do not assume the two companies use identical wording or the same fields.

## Tasks
1. Inspect each supplied template, including page layout, tables, headers, footers, signature blocks and formatting.
2. Separate fixed wording from variable employee/offer information.
3. Identify required, optional and conditional fields.
4. Map each variable field to a clear HR form label.
5. Define company-to-template association.
6. Decide how templates are stored and rendered, based on the actual source format and the existing codebase.
7. Preserve the original wording and layout as closely as technically practical.
8. Provide a template preview or sample rendering for review before treating the template as ready.

## Candidate fields to check against the actual template
Only include a field if the source template requires it:
- Employee full name.
- Job title/designation.
- Department or work location.
- Offer date.
- Joining date.
- Basic salary.
- Allowances and other compensation components.
- Probation period.
- Contract/employment terms.
- Reporting manager.
- Authorized signatory details.

These are inspection prompts, not pre-approved fields or employment clauses.

## Template management
For the first release:
- HR or an administrator can select the relevant template.
- Template editing can remain restricted to a developer/administrator if a safe editing interface would delay delivery.
- Keep template versions identifiable so previously generated letters can be traced to the version used.

## Acceptance criteria
- Each active template is linked to the correct company.
- The system knows which fields are required by each template.
- No unresolved placeholders appear in a generated sample.
- Fixed wording is not silently rewritten.
- A sample output has been reviewed for content and layout.

## Deliverable
Configured company-specific templates and a verified field map for the HR input form.
