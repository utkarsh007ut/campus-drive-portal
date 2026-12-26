-- Stage 5B: Advanced Student Talent Management
-- Backward-compatible: V1 and V2 unchanged. All new columns nullable.
-- Existing records preserved; no data fabricated for existing students.

-- Student profile extensions (additive, nullable)
ALTER TABLE students
    ADD COLUMN headline VARCHAR(255) NULL,
    ADD COLUMN career_objective TEXT NULL,
    ADD COLUMN contact_email VARCHAR(255) NULL,
    ADD COLUMN linkedin_profile VARCHAR(500) NULL,
    ADD COLUMN github_profile VARCHAR(500) NULL,
    ADD COLUMN portfolio_url VARCHAR(500) NULL,
    ADD COLUMN preferred_job_roles VARCHAR(500) NULL,
    ADD COLUMN preferred_locations VARCHAR(500) NULL,
    ADD COLUMN preferred_work_mode VARCHAR(30) NULL,
    ADD COLUMN preferred_employment_type VARCHAR(30) NULL,
    ADD COLUMN placement_availability_start DATETIME(6) NULL,
    ADD COLUMN preferred_work_schedule VARCHAR(100) NULL,
    ADD COLUMN enrollment_number VARCHAR(100) NULL,
    ADD COLUMN specialization VARCHAR(100) NULL,
    ADD COLUMN current_semester INT NULL,
    ADD COLUMN academic_verification_status VARCHAR(30) NULL DEFAULT 'UNVERIFIED',
    ADD COLUMN academic_verified_by_college_id BIGINT NULL,
    ADD COLUMN academic_verified_at DATETIME(6) NULL,
    ADD COLUMN historical_backlogs INT NULL,
    ADD COLUMN updated_at DATETIME(6) NULL,
    ADD CONSTRAINT uq_students_college_enrollment UNIQUE (college_id, enrollment_number);

-- Student skills (structured, normalized)
CREATE TABLE student_skills (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NULL,
    proficiency_level VARCHAR(30) NULL,
    experience_months INT NULL,
    created_at DATETIME(6) NULL,
    updated_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_student_skills_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT uq_student_skill_name UNIQUE (student_id, skill_name)
);

CREATE INDEX idx_student_skills_student ON student_skills(student_id);
CREATE INDEX idx_student_skills_name ON student_skills(skill_name);

-- Certifications
CREATE TABLE certifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    issuing_organization VARCHAR(255) NOT NULL,
    issue_date DATE NULL,
    expiration_date DATE NULL,
    credential_id VARCHAR(255) NULL,
    verification_url VARCHAR(1000) NULL,
    description TEXT NULL,
    created_at DATETIME(6) NULL,
    updated_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_certifications_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
);

CREATE INDEX idx_certifications_student ON certifications(student_id);

-- Achievements
CREATE TABLE achievements (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(100) NULL,
    organization VARCHAR(255) NULL,
    achievement_date DATE NULL,
    description TEXT NULL,
    supporting_url VARCHAR(1000) NULL,
    created_at DATETIME(6) NULL,
    updated_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_achievements_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
);

CREATE INDEX idx_achievements_student ON achievements(student_id);

-- Projects
CREATE TABLE projects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NULL,
    technologies_used VARCHAR(1000) NULL,
    project_type VARCHAR(30) NULL,
    contribution TEXT NULL,
    start_date DATE NULL,
    completion_date DATE NULL,
    github_url VARCHAR(1000) NULL,
    live_demo_url VARCHAR(1000) NULL,
    status VARCHAR(30) NULL,
    created_at DATETIME(6) NULL,
    updated_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_projects_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
);

CREATE INDEX idx_projects_student ON projects(student_id);
CREATE INDEX idx_projects_status ON projects(status);

-- Resumes (file metadata only; actual file stored outside web root)
CREATE TABLE resumes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    upload_timestamp DATETIME(6) NULL,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_resumes_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
);

CREATE INDEX idx_resumes_student ON resumes(student_id);
CREATE INDEX idx_resumes_active ON resumes(student_id, is_active);

-- Semester-wise academic records
CREATE TABLE academic_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    semester INT NOT NULL,
    academic_year INT NULL,
    qualification VARCHAR(100) NULL,
    institution VARCHAR(255) NULL,
    cgpa DECIMAL(4,2) NULL,
    sgpa DECIMAL(4,2) NULL,
    percentage DECIMAL(5,2) NULL,
    backlogs INT NULL,
    subjects_passed INT NULL,
    subjects_total INT NULL,
    verification_status VARCHAR(30) NULL DEFAULT 'UNVERIFIED',
    verified_by_college_id BIGINT NULL,
    verified_at DATETIME(6) NULL,
    created_at DATETIME(6) NULL,
    updated_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_academic_records_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT uq_academic_record_semester UNIQUE (student_id, semester)
);

CREATE INDEX idx_academic_records_student ON academic_records(student_id);

-- Structured previous educational qualifications (independent of semester records)
CREATE TABLE educational_qualifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    qualification_type VARCHAR(30) NOT NULL,
    degree_title VARCHAR(200) NOT NULL,
    institution_name VARCHAR(255) NOT NULL,
    board_or_university VARCHAR(255) NULL,
    field_of_study VARCHAR(150) NULL,
    start_year INT NULL,
    completion_year INT NULL,
    status VARCHAR(30) NOT NULL,
    percentage DECIMAL(5,2) NULL,
    cgpa DECIMAL(5,2) NULL,
    max_cgpa DECIMAL(5,2) NULL,
    description TEXT NULL,
    verification_status VARCHAR(30) NULL DEFAULT 'UNVERIFIED',
    verified_by_college_id BIGINT NULL,
    verified_at DATETIME(6) NULL,
    created_at DATETIME(6) NULL,
    updated_at DATETIME(6) NULL,
    qualification_fingerprint VARCHAR(64) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_educational_qualifications_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT uq_educational_qualification_fingerprint UNIQUE (student_id, qualification_fingerprint)
);

CREATE INDEX idx_educational_qualifications_student ON educational_qualifications(student_id);
-- Ensure at most one active resume per student (enforced at application level too)
-- No unique index here because soft-deleted resumes may exist; application logic enforces single active.
