# Milestone 1 — Foundation and Scope

## Objective
Prepare the existing Document Builder application for a small, working offer-letter generation release without disrupting the current project foundation.

## Functional scope
- Support two companies:
  - Frank Foods
  - Frank Legacy General Trading
- Support offer-letter templates belonging to a company.
- Allow an authorized HR user to start an offer-letter generation.
- Keep the workflow straightforward and usable on a desktop browser.

## Tasks
1. Inspect the existing frontend, backend, database migrations and current application flow.
2. Identify reusable authentication, navigation, organization/company and document components.
3. Confirm the current development environment and how the application is started.
4. Identify the smallest database and API changes needed for the offer-letter workflow.
5. Record any existing features that must be preserved.
6. Produce a short implementation plan before modifying code.

## Proposed minimum entities
These are conceptual requirements, not a mandate to create these exact tables if the project already has equivalent structures:
- Company: Frank Foods or Frank Legacy General Trading.
- Offer-letter template: a template assigned to one company.
- Template version: a versioned copy of the template used for generation.
- Generated offer letter: employee/offer details, generation metadata and document location or stored output.

## Acceptance criteria
- The current application still builds and runs.
- The existing project stack and package structure are retained.
- The two companies can be represented in the application.
- The implementation plan identifies the files and migrations that will be changed.
- No unrelated identity, role or platform architecture is implemented as part of this milestone.

## Deliverable
A working development baseline and a concise list of implementation changes required for Milestone 2.
