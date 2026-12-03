-- Built-in templates live in tenant 'global' and are visible to every tenant (read-only).
INSERT INTO template_templates (tenant_id, category, name, description, thumbnail_url, content, tags, built_in, created_by, created_at)
VALUES ('global', 'PAGE', 'CRUD List Page', 'Searchable data table with create / edit / delete actions bound to a REST datasource',
        '/assets/templates/crud-list.png',
        '{"type":"page","name":"{{pageName}}","title":"{{title}}","layout":"single-column","widgets":[{"type":"heading","text":"{{title}}"},{"type":"toolbar","children":[{"type":"search-input","placeholder":"Search {{entityName}}"},{"type":"button","label":"New {{entityName}}","action":"navigate","target":"{{formPage}}"}]},{"type":"table","datasource":"{{apiPath}}","pageSize":20,"columns":[],"rowActions":["edit","delete"]}]}',
        'crud,table,list', 1, 'system', CURRENT_TIMESTAMP);

INSERT INTO template_templates (tenant_id, category, name, description, thumbnail_url, content, tags, built_in, created_by, created_at)
VALUES ('global', 'PAGE', 'Login Page', 'Centered username / password login card that calls identity-service',
        '/assets/templates/login.png',
        '{"type":"page","name":"login","title":"{{appName}} - Sign in","layout":"centered","widgets":[{"type":"card","children":[{"type":"image","src":"{{logoUrl}}"},{"type":"heading","text":"Sign in to {{appName}}"},{"type":"form","submit":{"method":"POST","url":"/api/v1/auth/login"},"components":[{"type":"textfield","key":"username","label":"Username","validate":{"required":true}},{"type":"password","key":"password","label":"Password","validate":{"required":true}},{"type":"button","label":"Sign in","action":"submit"}]}]}]}',
        'auth,login', 1, 'system', CURRENT_TIMESTAMP);

INSERT INTO template_templates (tenant_id, category, name, description, thumbnail_url, content, tags, built_in, created_by, created_at)
VALUES ('global', 'FORM', 'Leave Request Form', 'Employee leave request with type, dates and reason, ready for an approval workflow',
        '/assets/templates/leave-request.png',
        '{"display":"form","title":"{{title}}","components":[{"type":"textfield","key":"employeeName","label":"Employee","validate":{"required":true,"maxLength":100}},{"type":"select","key":"leaveType","label":"Leave type","data":{"values":[{"label":"Annual","value":"ANNUAL"},{"label":"Sick","value":"SICK"},{"label":"Unpaid","value":"UNPAID"}]},"validate":{"required":true}},{"type":"datetime","key":"fromDate","label":"From","enableTime":false,"validate":{"required":true}},{"type":"datetime","key":"toDate","label":"To","enableTime":false,"validate":{"required":true}},{"type":"textarea","key":"reason","label":"Reason","validate":{"maxLength":500}},{"type":"button","label":"Submit","action":"submit"}],"workflow":"{{workflowKey}}"}',
        'hr,leave,form,workflow', 1, 'system', CURRENT_TIMESTAMP);

INSERT INTO template_templates (tenant_id, category, name, description, thumbnail_url, content, tags, built_in, created_by, created_at)
VALUES ('global', 'PAGE', 'Dashboard Page', 'KPI cards on top, a chart and a recent-items table',
        '/assets/templates/dashboard.png',
        '{"type":"page","name":"{{pageName}}","title":"{{title}}","layout":"grid","widgets":[{"type":"stat-card","label":"Total","datasource":"{{kpiQuery}}","span":3},{"type":"stat-card","label":"Open","datasource":"{{kpiQuery}}","span":3},{"type":"stat-card","label":"Closed","datasource":"{{kpiQuery}}","span":3},{"type":"chart","chartType":"bar","datasource":"{{chartQuery}}","span":8},{"type":"table","datasource":"{{tableQuery}}","pageSize":5,"span":4}]}',
        'dashboard,kpi,chart', 1, 'system', CURRENT_TIMESTAMP);
