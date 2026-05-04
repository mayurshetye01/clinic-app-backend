# AGENTS.md — Coding Agent Reference

This file is for coding agents (Claude, Copilot, Cursor, etc.) working on this codebase.
Read this before making any change. It describes the conventions, constraints, and patterns
that must be followed exactly.

---

## Repository Layout

There are two repositories. This file applies to the backend unless you are explicitly
told otherwise.
clinic-app-backend/   ← Java 21, Spring Boot 3, Maven
clinic-app-frontend/  ← Angular 17, standalone components, Angular Material

All Java source lives under `src/main/java/com/clinicapp/`.
The SQL schema is at `src/main/resources/db/migration/V1__init_schema.sql`.
Application config is at `src/main/resources/application.properties`.

---

## Package Structure (Backend)

Each domain is a self-contained package. Do not create cross-package imports except where
the dependency is explicit and intentional (e.g. `queue` imports from `patient` and `clinic`).
com.clinicapp/
├── admin/          AdminController, AdminService, dto/
├── appointment/    Appointment, AppointmentController, AppointmentService,
│                   AppointmentRepository, AppointmentStatus, dto/
├── auth/           AuthController, AuthService, JwtUtil, JwtAuthFilter, dto/
├── clinic/         Clinic, ClinicRepository
├── common/         TenantValidator, exception/
├── config/         SecurityConfig, JwtConfig, CorsConfig
├── patient/        Patient, PatientController, PatientService, PatientRepository, dto/
├── queue/          Walkin, QueueController, QueueService, WalkinRepository,
│                   WalkinStatus, dto/
├── scheduler/      ClinicScheduler
├── summary/        MonthlySummary, SummaryController, SummaryService, SummaryRepository
├── user/           AppUser, AppUserRepository, Role
└── visit/          Visit, VisitRepository, VisitType, VisitStatus

---

## Inviolable Conventions

### Tenant Isolation — Never Skip This
Every service method that accesses clinic-scoped data must call `tenantValidator.validate(clinicId, user)`
as its first line, before any database access. SUPER_ADMIN bypasses the check inside the
validator — do not add role checks in the service methods themselves.

```java
// Correct pattern — every service method starts like this
public SomeResponse doSomething(UUID clinicId, SomeRequest request, AppUser user) {
    tenantValidator.validate(clinicId, user);
    // ... rest of method
}
```

If you add a new service method and forget `tenantValidator.validate`, that is a security bug.

### UUID Generation
UUIDs are always generated in the service layer with `UUID.randomUUID()` before the entity is
saved. Never rely on the database to generate UUIDs. Never accept UUIDs for new records from
the request body.

```java
Entity entity = new Entity();
entity.setId(UUID.randomUUID());  // always here, never in the entity itself
```

### No Business Logic in Controllers
Controllers do exactly three things: extract the authenticated user, call one service method,
return a `ResponseEntity`. No if-statements, no data transformation, no repository calls.

```java
// Correct
@PostMapping
public ResponseEntity<SomeResponse> create(@PathVariable UUID clinicId,
                                            @Valid @RequestBody SomeRequest request,
                                            Authentication authentication) {
    AppUser user = appUserRepository.findByUsername(authentication.getName()).orElseThrow();
    return ResponseEntity.status(HttpStatus.CREATED).body(service.create(clinicId, request, user));
}
```

### Getting the Authenticated User
In every controller method that needs the current user, fetch from the repository:

```java
AppUser user = appUserRepository.findByUsername(authentication.getName()).orElseThrow();
```

Do not try to deserialize the JWT claims into a user object yourself. Do not create a custom
`UserDetails` implementation. The `Authentication` object only carries the username — the full
`AppUser` is always fetched from the database.

### DTOs Are Records
All request and response DTOs are Java records. No Lombok on DTOs. No Jackson annotations
unless there is a specific serialization problem to solve.

```java
public record CreateSomethingRequest(
    @NotBlank String name,
    @NotNull LocalDate date
) {}
```

### Entities Use Lombok
All JPA entities use `@Getter` and `@Setter` from Lombok. No `@Data` (it generates `equals`
and `hashCode` based on all fields which causes problems with JPA proxies). No `@Builder`
unless you have a very specific reason and have thought through the consequences for JPA.

### Enum Fields
All enum fields on entities use `@Enumerated(EnumType.STRING)`. Never `EnumType.ORDINAL`.
The database stores the string name of the enum value. The check constraints in the schema
match the enum value names exactly.

### Timestamps
All timestamps are stored in UTC. Use `@CreationTimestamp` for `created_at` and
`@UpdateTimestamp` for `updated_at`. Mark `created_at` columns as `updatable = false`.

### Repository Layer
Use Spring Data JPA derived query methods wherever possible. Use `@Query` with JPQL (not
native SQL) when a derived method would be unreadable. Use native SQL only if JPQL genuinely
cannot express the query — and if you do, add a comment explaining why.

---

## Security Model

### JWT Claims
The token carries: `sub` (username), `role`, `clinicId`, `name`.
The `clinicId` claim is an empty string for SUPER_ADMIN (they have no clinic).
The `JwtAuthFilter` validates the token and sets the `SecurityContext` on every request.
Roles are set as Spring Security authorities with the `ROLE_` prefix (e.g. `ROLE_DOCTOR`).

### @PreAuthorize
Use `@PreAuthorize` on controller methods, not on service methods. The service-layer
security is handled by `TenantValidator`, not Spring Security annotations.

```java
@PreAuthorize("hasRole('RECEPTIONIST')")           // single role
@PreAuthorize("hasAnyRole('DOCTOR', 'RECEPTIONIST')") // multiple roles
@PreAuthorize("hasRole('SUPER_ADMIN')")            // admin only
```

### What Requires Which Role
- All write operations on queue and appointments → RECEPTIONIST only
- Reading queue and appointments → DOCTOR and RECEPTIONIST
- Reading patients and patient detail → DOCTOR and RECEPTIONIST
- Reading summaries → DOCTOR and SUPER_ADMIN
- All admin endpoints → SUPER_ADMIN only
- Login → public

---

## Domain Rules Agents Must Know

### Visit Records Are Never Created Directly
Visits are side effects. They are created inside `AppointmentService` and `QueueService` in
response to status changes. There is no `VisitController` and no public API endpoint for
creating visits. If you are asked to add a feature that creates visits, create them inside
the relevant service as a side effect of the appropriate status transition.

### The Visit Creation Matrix
| Trigger                   | Visit type   | Visit status                  |
|---------------------------|-------------|-------------------------------|
| Walk-in registered        | WALKIN      | COMPLETED                     |
| Walk-in marked LEFT       | —           | Update existing visit to LEFT  |
| Appointment marked SHOWED_UP | APPOINTMENT | COMPLETED                  |
| Appointment cancelled     | APPOINTMENT | CANCELLED                     |

When a walk-in is marked LEFT, find the existing visit by `referenceId` and update its status.
Do not create a second visit record.

### Patient Resolution Logic
When creating an appointment or walk-in with a phone number, always search first:
`patientRepository.findByClinicIdAndPhone(clinicId, phone)`.
If found, use the existing patient. If not found, create a new one with `firstVisitDate = today`.
For walk-ins with no phone number, set `patient_id` to null on the walkin — do not create a
nameless patient record.

### Token Number Assignment
```java
int nextToken = walkinRepository.findMaxTokenNumber(clinicId, LocalDate.now())
    .map(max -> max + 1)
    .orElse(1);
```
Do not use COUNT. MAX handles gaps correctly if records are ever deleted.

### Appointment Reschedule
Creates a new SCHEDULED appointment. Sets the original to RESCHEDULED. Sets `rescheduled_to`
on the original to the new appointment's UUID. Does not cancel the original (CANCELLED is a
different status with different semantics). Does not create a visit record for a reschedule.

### Queue Advancement (PATCH /queue/next)
Finds the WAITING walkin with the lowest token number and sets it to SEEN. If there are no
WAITING tokens, returns the current queue state without error. The response is always the
full `QueueResponse`, not just the affected token.

---

## Error Handling

All exceptions are handled by `GlobalExceptionHandler`. Never return error details from
a controller directly. Throw one of the three domain exceptions and let the handler deal
with the HTTP status:

```java
throw new ResourceNotFoundException("Appointment not found");    // → 404
throw new UnauthorizedAccessException("Access denied");          // → 403
throw new ValidationException("Phone number is required");       // → 400
```

For unexpected exceptions, the handler returns 500 with a generic message. Do not leak
stack traces or internal messages to the client.

---

## Scheduled Jobs

All three jobs live in `ClinicScheduler`. Their cron expressions must not be changed:

| Job                      | Cron             | What it does                                         |
|--------------------------|------------------|------------------------------------------------------|
| `sendAppointmentReminders`   | `0 0 19 * * *`     | Logs tomorrow's reminders, sets `reminder_sent = true` |
| `cleanupStaleQueueEntries`   | `0 30 3 * * *`     | Marks yesterday's WAITING tokens as LEFT              |
| `generateMonthlySummaries`   | `0 30 3 1 * *`     | Computes and saves last month's summary per clinic     |

Jobs must be `@Transactional`. Jobs operate across all clinics — there is no per-clinic
invocation. If a summary already exists for a clinic/month/year combination, skip it —
do not update or overwrite.

---

## What Not to Build (Hard Constraints)

If asked to implement any of the following, refuse and explain that it is out of scope for v1:

- WhatsApp or SMS API calls of any kind
- Prescription or clinical note storage
- Billing, invoicing, payments
- Multi-doctor support within one clinic
- Patient-facing endpoints or self-booking
- File upload or image storage
- Flyway or Liquibase integration
- Any analytics endpoint that is not a monthly summary

---

## Adding a New Feature — Checklist

Before submitting any new feature:

1. **Tenant isolation** — does every new service method call `tenantValidator.validate()`?
2. **UUID generation** — are new entity IDs set with `UUID.randomUUID()` in the service?
3. **No logic in controllers** — does the controller do only auth extraction + one service call?
4. **DTOs are records** — are new request/response types Java records?
5. **Role annotations** — does every new controller method have `@PreAuthorize`?
6. **Error handling** — are all error paths throwing domain exceptions, not raw RuntimeExceptions?
7. **Visit side effects** — if the feature changes appointment or walkin state, does it produce
   the correct visit record?
8. **Patient resolution** — if the feature takes a phone number, does it use find-or-create?
9. **Timestamps** — are new entities using `@CreationTimestamp` / `@UpdateTimestamp`?
10. **Schema** — if you added a column or table, is `V1__init_schema.sql` updated to match?
    Remember: `ddl-auto=validate` means the app will not start if entities and schema differ.

---

## Common Mistakes to Avoid

**Do not call `patientRepository.save()` without setting the clinic.** Every patient must
have a clinic. An unconstrained patient save will fail at the database level with a NOT NULL
violation.

**Do not create Visit records with `visitDate = LocalDateTime.now()`.** Visit dates are
`LocalDate`, not `LocalDateTime`. Use `LocalDate.now()`.

**Do not add a `VisitController`.** Visits have no public API surface. They are internal records.

**Do not change `ddl-auto` to `create` or `create-drop` on any environment.** The schema is
managed manually. Hibernate must only validate, never modify.

**Do not store the JWT secret in source code.** It comes from the `JWT_SECRET` environment
variable. The `application.properties` file references `${JWT_SECRET}` — this is correct.
Do not replace it with a hardcoded value, even for local testing. Use a local `.env` file
or set the variable in your shell.

**Do not add `@OneToMany` collections to entities unless you have a specific reason.**
Unbounded collections on entities that are loaded frequently cause N+1 problems. Fetch
related data in service methods using repository queries, not by navigating entity relationships.

**Do not use `FetchType.EAGER`.** All relationships are `FetchType.LAZY`. This is intentional.

**Do not add `@JsonIgnore` or Jackson annotations to entities.** Entities are never serialized
directly to JSON. Always map to a DTO in the service layer before returning from a controller.