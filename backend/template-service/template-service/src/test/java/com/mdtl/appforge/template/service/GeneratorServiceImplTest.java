package com.mdtl.appforge.template.service;

import com.mdtl.appforge.template.dto.response.GeneratedFile;
import com.mdtl.appforge.template.exception.BusinessRuleException;
import com.mdtl.appforge.template.mapper.JsonSupport;
import com.mdtl.appforge.template.service.generator.*;
import com.mdtl.appforge.template.service.impl.GeneratorServiceImpl;
import com.mdtl.appforge.template.service.jdl.JdlParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeneratorServiceImplTest {

    private static final String JDL = """
            entity Department { name String required maxlength(80) unique }
            entity Employee {
              firstName String required maxlength(100) pattern(/^[A-Za-z ]+$/)
              salary BigDecimal min(0) max(1000000)
              notes TextBlob
              active Boolean
              joinedOn LocalDate
              status Status required
            }
            entity Skill { title String }
            enum Status { ACTIVE, LEFT }
            relationship ManyToOne { Employee{department required} to Department }
            relationship ManyToMany { Employee{skills} to Skill }
            relationship OneToMany { Department{projects} to Skill }
            """;

    private EntityModelService models;
    private GeneratorServiceImpl service;
    private Map<String, String> files;

    @BeforeEach
    void setUp() {
        models = mock(EntityModelService.class);
        when(models.modelsOf("t1", 5L)).thenReturn(JdlParser.parse(JDL));
        service = new GeneratorServiceImpl(models, new SqlGenerator(), new JavaGenerator(), new AngularGenerator(),
                new DesignerGenerator(), "com.acme.gen");
        files = new LinkedHashMap<>();
        for (GeneratedFile f : service.preview("t1", 5L).files()) {
            files.put(f.path(), f.content());
        }
    }

    @Test
    void sqlDdlHasTablesConstraintsAndForeignKeys() {
        String sql = files.get(SqlGenerator.PATH);
        assertThat(sql).contains("CREATE TABLE employee (", "id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY",
                "first_name NVARCHAR(100) NOT NULL", "salary DECIMAL(19,4) NULL CONSTRAINT ck_employee_salary CHECK "
                        + "(salary >= 0 AND salary <= 1000000)",
                "notes NVARCHAR(MAX) NULL", "active BIT NULL", "joined_on DATE NULL",
                "status IN ('ACTIVE', 'LEFT')", "department_id BIGINT NOT NULL",
                "CONSTRAINT uk_department_name UNIQUE (name)",
                "CREATE TABLE employee_skills (", "PRIMARY KEY (employee_id, skill_id)",
                "ALTER TABLE employee ADD CONSTRAINT fk_employee_department_id FOREIGN KEY (department_id) "
                        + "REFERENCES department (id);",
                "ALTER TABLE skill ADD CONSTRAINT fk_skill_department_id FOREIGN KEY (department_id)");
        assertThat(sql).contains("department_id BIGINT NULL");
    }

    @Test
    void javaSourcesFollowAppForgeLayout() {
        String root = "backend/src/main/java/com/acme/gen/app5/";
        assertThat(files).containsKeys(root + "entity/EmployeeEntity.java", root + "repository/EmployeeRepository.java",
                root + "dto/request/EmployeeRequest.java", root + "dto/response/EmployeeResponse.java",
                root + "mapper/EmployeeMapper.java", root + "service/EmployeeService.java",
                root + "service/impl/EmployeeServiceImpl.java", root + "controller/EmployeeController.java",
                root + "constants/Status.java");
        assertThat(files.get(root + "entity/EmployeeEntity.java")).contains("package com.acme.gen.app5.entity;",
                "@Table(name = \"employee\")", "@Enumerated(EnumType.STRING)", "private Status status;",
                "@ManyToOne(fetch = FetchType.LAZY, optional = false)", "@JoinColumn(name = \"department_id\")",
                "@JoinTable(name = \"employee_skills\"", "private Set<SkillEntity> skills");
        assertThat(files.get(root + "entity/DepartmentEntity.java"))
                .contains("@OneToMany\n    @JoinColumn(name = \"department_id\")");
        assertThat(files.get(root + "dto/request/EmployeeRequest.java")).contains("@NotBlank @Size(max = 100)",
                "@Pattern(regexp = \"^[A-Za-z ]+$\")", "@DecimalMin(\"0\") @DecimalMax(\"1000000\") BigDecimal salary",
                "@NotNull Long departmentId");
        assertThat(files.get(root + "controller/EmployeeController.java"))
                .contains("@RequestMapping(\"/api/v1/employees\")", "@PostMapping", "@DeleteMapping(\"/{id}\")");
        assertThat(files.get(root + "service/impl/EmployeeServiceImpl.java"))
                .contains("DepartmentRepository departmentRepository", "departmentRepository.findById(r.departmentId())");
        assertThat(files.get(root + "constants/Status.java")).contains("public enum Status", "ACTIVE, LEFT");
    }

    @Test
    void angularComponentsAreGenerated() {
        String dir = AngularGenerator.ROOT + "employee/";
        assertThat(files.get(dir + "employee.service.ts")).contains("private readonly url = '/api/v1/employees';");
        assertThat(files.get(dir + "employee-list.component.ts")).contains("selector: 'af-employee-list'",
                "standalone: true", "signal<Employee[]>", "<th>First Name</th>");
        assertThat(files.get(dir + "employee-form.component.ts")).contains("ReactiveFormsModule",
                "firstName: [null, [Validators.required, Validators.maxLength(100), Validators.pattern(",
                "salary: [null, [Validators.min(0), Validators.max(1000000)]]", "<option value=\"ACTIVE\">",
                "departmentId: [null, [Validators.required]]");
        assertThat(files.get(dir + "employee.model.ts")).contains("status: 'ACTIVE' | 'LEFT';");
    }

    @Test
    void designerPagesAndFormSchemaAreValidJson() {
        JsonNode list = JsonSupport.readTree(files.get(DesignerGenerator.PAGES + "employee-list.page.json"));
        assertThat(list.get("type").asString()).isEqualTo("page");
        assertThat(list.get("widgets").get(1).get("type").asString()).isEqualTo("table");
        assertThat(list.get("widgets").get(1).get("datasource").get("url").asString()).isEqualTo("/api/v1/employees");

        JsonNode page = JsonSupport.readTree(files.get(DesignerGenerator.PAGES + "employee-form.page.json"));
        assertThat(page.get("name").asString()).isEqualTo("employee-form");

        JsonNode form = JsonSupport.readTree(files.get(DesignerGenerator.FORMS + "employee.form.json"));
        assertThat(form.get("display").asString()).isEqualTo("form");
        JsonNode first = form.get("components").get(0);
        assertThat(first.get("type").asString()).isEqualTo("textfield");
        assertThat(first.get("validate").get("required").asBoolean()).isTrue();
        assertThat(first.get("validate").get("maxLength").asInt()).isEqualTo(100);
        List<String> types = new ArrayList<>();
        form.get("components").forEach(c -> types.add(c.get("type").asString()));
        assertThat(types).contains("number", "textarea", "checkbox", "datetime", "select", "button");
    }

    @Test
    void zipContainsAllFilesUnderAppFolder() throws Exception {
        byte[] zip = service.download("t1", 5L);
        Map<String, String> entries = new HashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                entries.put(e.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        assertThat(entries).hasSize(files.size());
        assertThat(entries).containsKeys("app-5/README.md", "app-5/" + SqlGenerator.PATH,
                "app-5/backend/src/main/java/com/acme/gen/app5/controller/SkillController.java",
                "app-5/frontend/src/app/generated/skill/skill-form.component.ts",
                "app-5/designer/forms/department.form.json");
        assertThat(entries.get("app-5/README.md")).contains("Employee", "/api/v1/employees");
    }

    @Test
    void noModelsIsBusinessError() {
        when(models.modelsOf("t1", 9L)).thenReturn(List.of());
        assertThatThrownBy(() -> service.preview("t1", 9L)).isInstanceOf(BusinessRuleException.class);
    }
}
