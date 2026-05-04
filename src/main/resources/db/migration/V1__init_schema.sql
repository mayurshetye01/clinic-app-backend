CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE clinic (
                        id              UUID PRIMARY KEY,
                        name            VARCHAR(255) NOT NULL,
                        doctor_name     VARCHAR(255) NOT NULL,
                        address         VARCHAR(500),
                        town            VARCHAR(100),
                        phone           VARCHAR(20),
                        active          BOOLEAN NOT NULL DEFAULT true,
                        created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE app_user (
                          id              UUID PRIMARY KEY,
                          clinic_id       UUID REFERENCES clinic(id),
                          username        VARCHAR(100) NOT NULL UNIQUE,
                          password_hash   VARCHAR(255) NOT NULL,
                          role            VARCHAR(20) NOT NULL CHECK (role IN ('SUPER_ADMIN', 'DOCTOR', 'RECEPTIONIST')),
                          name            VARCHAR(255) NOT NULL,
                          phone           VARCHAR(20),
                          active          BOOLEAN NOT NULL DEFAULT true,
                          created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE patient (
                         id                  UUID PRIMARY KEY,
                         clinic_id           UUID NOT NULL REFERENCES clinic(id),
                         name                VARCHAR(255) NOT NULL,
                         phone               VARCHAR(20),
                         first_visit_date    DATE,
                         last_visit_date     DATE,
                         created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
                         CONSTRAINT uq_patient_clinic_phone UNIQUE (clinic_id, phone)
);

CREATE TABLE appointment (
                             id                  UUID PRIMARY KEY,
                             clinic_id           UUID NOT NULL REFERENCES clinic(id),
                             patient_id          UUID NOT NULL REFERENCES patient(id),
                             scheduled_date      DATE NOT NULL,
                             scheduled_time      TIME NOT NULL,
                             status              VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
                                 CHECK (status IN ('SCHEDULED','SHOWED_UP','CANCELLED','RESCHEDULED')),
                             reminder_sent       BOOLEAN NOT NULL DEFAULT false,
                             rescheduled_to      UUID REFERENCES appointment(id),
                             created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
                             updated_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE walkin (
                        id              UUID PRIMARY KEY,
                        clinic_id       UUID NOT NULL REFERENCES clinic(id),
                        patient_id      UUID REFERENCES patient(id),
                        token_number    INTEGER NOT NULL,
                        queue_date      DATE NOT NULL,
                        status          VARCHAR(20) NOT NULL DEFAULT 'WAITING'
                            CHECK (status IN ('WAITING','SEEN','LEFT')),
                        created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
                        updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
                        CONSTRAINT uq_walkin_token UNIQUE (clinic_id, queue_date, token_number)
);

CREATE TABLE visit (
                       id              UUID PRIMARY KEY,
                       clinic_id       UUID NOT NULL REFERENCES clinic(id),
                       patient_id      UUID REFERENCES patient(id),
                       visit_type      VARCHAR(20) NOT NULL CHECK (visit_type IN ('APPOINTMENT','WALKIN')),
                       reference_id    UUID NOT NULL,
                       visit_date      DATE NOT NULL,
                       status          VARCHAR(20) NOT NULL
                           CHECK (status IN ('COMPLETED','CANCELLED','NO_SHOW','LEFT')),
                       created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE monthly_summary (
                                 id                      UUID PRIMARY KEY,
                                 clinic_id               UUID NOT NULL REFERENCES clinic(id),
                                 month                   INTEGER NOT NULL CHECK (month BETWEEN 1 AND 12),
                                 year                    INTEGER NOT NULL,
                                 total_patients          INTEGER NOT NULL DEFAULT 0,
                                 appointment_noshows     INTEGER NOT NULL DEFAULT 0,
                                 busiest_day             VARCHAR(20),
                                 new_patients            INTEGER NOT NULL DEFAULT 0,
                                 returning_patients      INTEGER NOT NULL DEFAULT 0,
                                 whatsapp_sent           BOOLEAN NOT NULL DEFAULT false,
                                 created_at              TIMESTAMP NOT NULL DEFAULT NOW(),
                                 CONSTRAINT uq_summary_clinic_month_year UNIQUE (clinic_id, month, year)
);