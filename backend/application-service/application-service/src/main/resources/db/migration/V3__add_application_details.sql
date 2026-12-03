ALTER TABLE applications ADD category NVARCHAR(50) DEFAULT 'Custom' NOT NULL;
ALTER TABLE applications ADD target_users NVARCHAR(200) NULL;
ALTER TABLE applications ADD environment NVARCHAR(20) DEFAULT 'DEVELOPMENT' NOT NULL;
ALTER TABLE applications ADD folder NVARCHAR(100) DEFAULT 'My applications' NOT NULL;
ALTER TABLE applications ADD brand NVARCHAR(150) NULL;
ALTER TABLE applications ADD requirements NVARCHAR(MAX) NULL;
ALTER TABLE applications ADD template NVARCHAR(100) NULL;
CREATE INDEX ix_applications_tenant_folder ON applications (tenant_id, folder);
