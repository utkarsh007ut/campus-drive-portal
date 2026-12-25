# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

- Students — browse college-scoped jobs, apply, and track applications (primary audience for the job-facing surface).
- Colleges — register, manage students, review incoming drive proposals, publish jobs.
- Companies — propose campus drives to colleges, manage their drives, review applications.
- Admins — approve or reject pending colleges and companies.

## Product Purpose

Campus Drive Portal is a campus recruitment platform connecting students, colleges, and companies. It enables colleges to onboard students, companies to propose drives and post jobs, students to discover and apply to jobs, and admins to govern onboarding. Success means a secure, accessible, responsive recruitment workflow where applications are correctly scoped to colleges and authorization prevents IDOR and cross-college access.

## Positioning

A college-scoped recruitment platform where job and application visibility is bounded by college membership, with role-based dashboards for students, colleges, companies, and admins. (Inferred from existing dashboards and Stage 0 authorization findings.)

## Operating Context

- Role-based dashboards (student, college, company, admin) served as static HTML/CSS/vanilla JS from `src/main/resources/static/`.
- Java 21 Spring Boot 4.1.0 backend on port 9090 with JWT stateless bearer auth, Spring Data JPA + Hibernate 7.4.1 + MySQL 8.0.46.
- Users log in via `login.html` with role selection, register via `register.html`, then land on their role dashboard.
- Dev command: `./mvnw -q test` (CI verifies all tests); app runs on port 9090 with `dev`/`prod` profiles.

## Capabilities and Constraints

Capabilities (confirmed from existing UI):
- Login with role selection (Admin / College / Company / Student).
- Student: browse jobs, view my applications.
- College: add students, view incoming drives, view my jobs.
- Company: propose drives to selected colleges, view my drives, view applications.
- Admin: approve/reject pending colleges and companies.

Constraints (confirmed from handover.md and the project objective):
- Java 21, Spring Boot 4.1.0 — no upgrade.
- MySQL 8.0.46 persistence via Spring Data JPA/Hibernate 7.4.1.
- No unrelated features, framework upgrades, commits, or pushes without explicit approval.
- Preserve existing data and functionality; no breaking changes.
- Database credentials and JWT secret must be rotated before deployment; never commit secrets.
- Flyway V1 baseline validated on scratch databases; production database not yet migrated.
- Authorization fixes (IDOR, cross-college apply, unscoped job list) are pending Stage 1 work.
- XSS mitigation (unsafe `innerHTML`, inline `onclick`) is pending.
- CSP: remove inline `onclick`; enforce `script-src 'self'`; `style-src 'unsafe-inline'` temporarily.
- Generic `Invalid email or password` for all login failures.
- No resend-policy change.

## Brand Commitments

- Name: "Campus Drive Portal" (confirmed from page titles and `handover.md`).
- Visual identity: incumbent indigo/teal palette (`--primary: #1E2761`, `--accent: #4338ca`, `--success: #02A896`, `--danger: #B3392F`) in `src/main/resources/static/css/style.css` and `dashboard.css`. (Inferred from existing CSS; treated as evidence, not a binding redesign directive.)

## Evidence on Hand

- `handover.md` — project handover with architecture, Stage 0 audit findings (12 items), Stage 1 plan, decisions/approvals, DB structure, files inspected/modified/created.
- `src/main/resources/static/` — six HTML pages (login, register, student, college, company, admin dashboards), three CSS files, seven vanilla-JS modules.
- `src/main/java/com/campusdrive/portal/` — Spring Boot controllers, services, repositories, DTOs, entities.
- No `PRODUCT.md` or `DESIGN.md` exists yet. No `.impeccable/` config exists.

## Product Principles

1. College-scoped authorization: job and application visibility bounded by college membership; no IDOR or cross-college access.
2. Secure by default: generic auth failures, rotated secrets, CSP, security headers, no plaintext credentials.
3. Preserve and extend: keep existing functionality and data; add accessibility and responsiveness without breaking flows.
4. Role-appropriate UX: each dashboard serves its user's job (browse/apply, manage students, propose drives, govern onboarding).
5. Production quality: accessible, responsive, tested UI on a stable Java 21 / Spring Boot 4.1 stack.

## Accessibility & Inclusion

- Required standard: exceptional accessibility and responsiveness (per project objective). No specific WCAG level established yet — undecided.
- Known gap: stored XSS via `innerHTML` and inline event handlers must be mitigated (Stage 1).
