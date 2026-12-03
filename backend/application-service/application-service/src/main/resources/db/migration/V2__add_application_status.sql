ALTER TABLE applications ADD status NVARCHAR(20) DEFAULT 'DRAFT' NOT NULL;
ALTER TABLE applications ADD current_version INT DEFAULT 1 NOT NULL;
ALTER TABLE applications ADD published_at DATETIME2 NULL;
CREATE INDEX ix_applications_tenant_status ON applications (tenant_id, status);
