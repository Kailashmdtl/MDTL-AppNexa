ALTER TABLE runtime_deployments ADD name NVARCHAR(150) NULL;
ALTER TABLE runtime_deployments ADD environment NVARCHAR(20) DEFAULT 'DEVELOPMENT' NOT NULL;
ALTER TABLE runtime_deployments ADD notes NVARCHAR(2000) NULL;
