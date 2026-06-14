-- DDL del schema `annotation` (anotaciones positivas/negativas del libro de clases).
-- Mapeo 1:1 con la entidad JPA Annotation (Hibernate `validate` en dev debe cuadrar).

CREATE SCHEMA IF NOT EXISTS annotation;

-- ── Anotaciones ──────────────────────────────────────────────────────────────
CREATE TABLE annotation.annotations (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id      UUID          NOT NULL,
    teacher_id      UUID          NOT NULL,
    type            VARCHAR(10)   NOT NULL,
    content         VARCHAR(1000) NOT NULL,
    annotation_date DATE          NOT NULL,
    deleted_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    creator_user    UUID          NOT NULL,
    updater_user    UUID          NOT NULL,
    CONSTRAINT chk_annotation_type CHECK (type IN ('POSITIVE', 'NEGATIVE'))
);

CREATE INDEX idx_annotations_student_id ON annotation.annotations(student_id);
CREATE INDEX idx_annotations_teacher_id ON annotation.annotations(teacher_id);
CREATE INDEX idx_annotations_type       ON annotation.annotations(type);
