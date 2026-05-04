# Clinic Queue & Appointment Manager

A mobile-first, multi-tenant web application for solo doctor clinics in Tier 4 towns in Goa, India.
Built to replace the paper diary, eliminate manual reminder calls, and quietly build a patient
history as a byproduct of normal daily use.

---

## What This Product Does

The receptionist runs the app day-to-day. The doctor gets read-only visibility into their clinic
from their phone. There is no patient-facing interface. There is no self-booking.

A clinic is one doctor and one receptionist. That is the unit of tenancy. Everything in the system
is scoped to that clinic.

---

## The Three Roles

**SUPER_ADMIN**
The builder and operator. Onboards new clinics manually. Has read access across all tenants.
Never belongs to a clinic. There is exactly one SUPER_ADMIN and they are created directly in
the database — there is no signup or onboarding UI for this role.

**RECEPTIONIST**
The primary daily user. Logs walk-ins, manages appointments, advances the queue, and looks up
patients. All write operations go through this role.

**DOCTOR**
Read-only. Views the live queue, browses appointments by date, and reads monthly summaries.
The doctor's queue view auto-refreshes every 30 seconds so they can monitor from their phone
without touching the screen.

---

## Business Rules That Drive the Data Model

### Patient Identity
A patient is identified by their phone number within a clinic. If a receptionist enters a phone
number that already exists in that clinic, the system links to the existing patient record rather
than creating a duplicate. If no phone is provided (walk-in only), the visit is recorded with a
null patient link. Phone is mandatory for appointments — the system rejects appointment creation
without one.

### The Queue
Walk-ins get a token number. Token 1 is the first person of the day. Numbers never reset
mid-day. The receptionist presses "Next Patient" to advance the queue — this marks the
lowest-numbered WAITING token as SEEN. A patient can be marked LEFT individually at any time.
At 3:30 AM the system automatically marks all WAITING tokens from previous days as LEFT.

### Appointments
An appointment has four possible states: SCHEDULED, SHOWED_UP, CANCELLED, RESCHEDULED.
When a receptionist reschedules, the original appointment is marked RESCHEDULED and a new
SCHEDULED appointment is created. The two are linked via the `rescheduled_to` field on the
original. The patient is never duplicated during a reschedule.

### The Visit Log
Every patient interaction produces a Visit record. This is the canonical record of what happened.
Visits are never created directly by the API — they are always a side effect of something else:
- Walk-in registered → Visit created immediately (COMPLETED)
- Walk-in marked LEFT → Visit updated to LEFT
- Appointment marked SHOWED_UP → Visit created (COMPLETED)
- Appointment cancelled → Visit created (CANCELLED)

The visit log is what drives patient history, monthly summaries, and the last_visit_date field
on the patient record.

### Patient Dates
`first_visit_date` is set when the patient record is created and never updated.
`last_visit_date` is updated every time a visit record is created for that patient.

### Monthly Summaries
Generated automatically at 3:30 AM on the first of every month for the previous month.
Metrics computed per clinic: total patients seen, appointment no-shows, busiest day of week,
new patients, returning patients. A no-show is an appointment that remained in SCHEDULED status
through the end of the month — i.e., the patient neither showed up nor cancelled.

### WhatsApp (Version 1)
There is no WhatsApp API integration in this version. The scheduler computes who needs a reminder
and logs it to the console. A human (or a future automated job) handles the actual sending.
The `reminder_sent` flag on appointments is set to true after logging so reminders are not
logged twice. The `whatsapp_sent` flag on monthly summaries defaults to false and is set manually.

---

## What Is Explicitly Out of Scope for Version 1

Do not build any of the following, regardless of how natural it might seem:

- WhatsApp API integration (Interakt, Wati, or any other provider)
- Prescription writing or management
- Billing, invoicing, or payment collection
- Medicine inventory
- Multi-doctor clinics or multiple clinics per user account
- Patient self-booking portal
- SMS fallback for reminders
- In-app analytics dashboards or charts
- Native iOS or Android app
- Government health system integration
- Flyway or Liquibase (schema is applied manually via V1__init_schema.sql)

---

## Tech Stack Decisions

**Java 21 + Spring Boot 3** — long-term support, mature ecosystem, straightforward deployment
on Render.

**PostgreSQL** — relational data with strict clinic-level isolation. UUID primary keys throughout,
generated at the application layer.

**JWT (stateless)** — no server-side session state. Token carries role, clinicId, and name.
12-hour expiry. Stored in localStorage on the frontend.

**Angular 17 standalone components** — no NgModules. Services use the `inject()` function.
All HTTP calls are typed via model interfaces.

**Angular Material** — consistent mobile-friendly UI without custom design work.

**Render** — backend on a paid web service, frontend as a static site, PostgreSQL on a managed
instance. No Docker, no Kubernetes, no CI/CD pipeline in v1.

---

## Deployment Notes

The backend reads all secrets from environment variables. The frontend bakes the production API
URL into the Angular build via `environment.prod.ts` — there are no runtime environment variables
on the frontend.

The database schema is applied once by running `V1__init_schema.sql` directly against the
Render PostgreSQL instance. The Spring Boot app is set to `ddl-auto=validate` — it will refuse
to start if the schema does not match the entities.

The SUPER_ADMIN user must be inserted directly into the database. There is no UI for this.

CORS is configured to allow `localhost:4200` (development) and the Render frontend domain
(production) only.

---

## Multi-Tenancy Model

Tenant isolation is enforced at the service layer via `TenantValidator`. Every service method
that touches clinic-scoped data calls `tenantValidator.validate(clinicId, user)` before any
database operation. This compares the `clinicId` from the JWT claim against the `clinicId` in
the request path. A mismatch throws an `UnauthorizedAccessException`. SUPER_ADMIN bypasses
this check entirely. There is no row-level security at the database level — isolation is
entirely application-enforced.