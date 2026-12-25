-- Stage 5A: advanced job posting, lifecycle, eligibility fields, and student profile extensions.
-- Backward-compatible: existing rows remain valid/published.

ALTER TABLE jobs
    ADD COLUMN responsibilities TEXT NULL,
    ADD COLUMN required_qualifications TEXT NULL,
    ADD COLUMN required_skills TEXT NULL,
    ADD COLUMN preferred_skills TEXT NULL,
    ADD COLUMN location VARCHAR(255) NULL,
    ADD COLUMN work_mode VARCHAR(30) NULL,
    ADD COLUMN employment_type VARCHAR(30) NULL,
    ADD COLUMN min_salary BIGINT NULL,
    ADD COLUMN max_salary BIGINT NULL,
    ADD COLUMN salary_currency VARCHAR(10) NULL,
    ADD COLUMN compensation_period VARCHAR(30) NULL,
    ADD COLUMN stipend_amount BIGINT NULL,
    ADD COLUMN number_of_vacancies INT NULL,
    ADD COLUMN application_deadline DATETIME(6) NULL,
    ADD COLUMN benefits TEXT NULL,
    ADD COLUMN selection_process TEXT NULL,
    ADD COLUMN eligible_branches VARCHAR(500) NULL,
    ADD COLUMN eligible_graduation_year_min INT NULL,
    ADD COLUMN eligible_graduation_year_max INT NULL,
    ADD COLUMN max_active_backlogs INT NULL,
    ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED',
    ADD COLUMN created_at DATETIME(6) NULL,
    ADD COLUMN updated_at DATETIME(6) NULL,
    ADD COLUMN closed_at DATETIME(6) NULL;

-- Preserve existing published jobs and timestamps.
UPDATE jobs
SET status = 'PUBLISHED',
    created_at = COALESCE(created_at, published_at, CURRENT_TIMESTAMP(6)),
    updated_at = COALESCE(updated_at, published_at, CURRENT_TIMESTAMP(6))
WHERE status IS NULL OR status = '' OR status = 'PUBLISHED';

ALTER TABLE students
    ADD COLUMN branch VARCHAR(100) NULL,
    ADD COLUMN graduation_year INT NULL,
    ADD COLUMN active_backlogs INT NULL,
    ADD COLUMN qualifications VARCHAR(1000) NULL;

CREATE INDEX idx_jobs_status_deadline ON jobs (status, application_deadline);
CREATE INDEX idx_jobs_location ON jobs (location);
CREATE INDEX idx_jobs_work_mode ON jobs (work_mode);
CREATE INDEX idx_jobs_employment_type ON jobs (employment_type);
CREATE INDEX idx_jobs_min_salary ON jobs (min_salary);
CREATE INDEX idx_jobs_max_salary ON jobs (max_salary);
