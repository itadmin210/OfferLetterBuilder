# Milestone 3 — Offer-Letter Generation

## Objective
Implement the end-to-end HR workflow to create an offer letter from a selected company template.

## HR workflow
1. Open the offer-letter generation page.
2. Select Frank Foods or Frank Legacy General Trading.
3. Select an active offer-letter template available to that company.
4. Complete the employee and offer details required by that template.
5. Validate the information.
6. Generate the offer letter.
7. Preview the generated document.
8. Download the final document as a PDF.

## Frontend requirements
- A clear, short form with labels understandable to HR users.
- Show only fields required by the selected template, including conditional fields where applicable.
- Mark required fields and explain validation errors.
- Preserve entered values if validation fails.
- Provide a clear Generate action.
- Show a readable preview before download.
- Provide a PDF download action.

## Backend requirements
- Validate company, template and submitted field values.
- Ensure the selected template belongs to the selected company and is active.
- Render submitted values into the template without treating user-entered text as executable content.
- Prevent unresolved template placeholders from reaching the final output.
- Generate a PDF with the template's intended layout.
- Record generation metadata, including the generating user, timestamp, company, template and template version where supported.
- Store the generated file securely or use the project's existing document-storage approach.
- Do not expose generated offer letters to users who are not authorized to access them.

## Data integrity
- Preserve a snapshot or reference to the template version used for each generated letter.
- Do not allow later template edits to silently change previously generated letters.
- Avoid storing unnecessary employee personal information.
- Do not log sensitive employee or salary data in application logs.

## Acceptance criteria
- HR can generate a complete letter for each supported company.
- Required-field validation works.
- The preview matches the approved template.
- The PDF opens and prints correctly.
- No placeholder tokens remain in the final output.
- A generated letter can be traced to its company, template/version and generating user.
- Unauthorized users cannot access the generated letter.

## Deliverable
A working offer-letter generation flow with preview and PDF download.
