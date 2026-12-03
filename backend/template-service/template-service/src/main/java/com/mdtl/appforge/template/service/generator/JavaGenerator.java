package com.mdtl.appforge.template.service.generator;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.constants.RelationType;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;
import com.mdtl.appforge.template.dto.response.GeneratedFile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Spring Boot sources in the standard AppForge layout:
 * entity/, repository/, dto/request, dto/response, mapper/, service/ + service/impl/, controller/, constants/ (enums).
 */
@Component
public class JavaGenerator {

    public List<GeneratedFile> generate(ModelSupport model, String basePackage) {
        List<GeneratedFile> files = new ArrayList<>();
        String root = "backend/src/main/java/" + basePackage.replace('.', '/') + "/";
        for (Map.Entry<String, List<String>> e : model.enums().entrySet()) {
            files.add(java(root + "constants/" + e.getKey() + ".java", enumSource(basePackage, e.getKey(), e.getValue())));
        }
        for (EntityModel m : model.entities()) {
            String n = m.name();
            files.add(java(root + "entity/" + n + "Entity.java", entity(model, basePackage, m)));
            files.add(java(root + "repository/" + n + "Repository.java", repository(basePackage, m)));
            files.add(java(root + "dto/request/" + n + "Request.java", request(model, basePackage, m)));
            files.add(java(root + "dto/response/" + n + "Response.java", response(model, basePackage, m)));
            files.add(java(root + "mapper/" + n + "Mapper.java", mapper(basePackage, m)));
            files.add(java(root + "service/" + n + "Service.java", service(basePackage, m)));
            files.add(java(root + "service/impl/" + n + "ServiceImpl.java", serviceImpl(basePackage, m)));
            files.add(java(root + "controller/" + n + "Controller.java", controller(basePackage, m)));
        }
        return files;
    }

    private static GeneratedFile java(String path, String content) {
        return new GeneratedFile(path, "java", content);
    }

    static String javaType(FieldDefinition f) {
        return switch (f.type()) {
            case STRING, TEXT -> "String";
            case INTEGER -> "Integer";
            case LONG -> "Long";
            case DECIMAL -> "BigDecimal";
            case BOOLEAN -> "Boolean";
            case DATE -> "LocalDate";
            case DATETIME -> "Instant";
            case ENUM -> ModelSupport.enumName(f);
        };
    }

    private static String commonImports(String pkg, ModelSupport model, boolean includeEnums) {
        StringBuilder sb = new StringBuilder();
        if (includeEnums && !model.enums().isEmpty()) {
            sb.append("import ").append(pkg).append(".constants.*;\n");
        }
        sb.append("import java.math.BigDecimal;\nimport java.time.Instant;\nimport java.time.LocalDate;\n");
        return sb.toString();
    }

    private String enumSource(String pkg, String name, List<String> values) {
        return "package " + pkg + ".constants;\n\npublic enum " + name + " {\n    " + String.join(", ", values)
                + "\n}\n";
    }

    String entity(ModelSupport model, String pkg, EntityModel m) {
        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(pkg).append(".entity;\n\n");
        sb.append(commonImports(pkg, model, true));
        sb.append("import jakarta.persistence.*;\nimport lombok.Getter;\nimport lombok.NoArgsConstructor;\n")
                .append("import lombok.Setter;\n\nimport java.util.*;\n\n");
        sb.append("@Entity\n@Table(name = \"").append(m.tableName()).append("\")\n")
                .append("@Getter\n@Setter\n@NoArgsConstructor\npublic class ").append(m.name()).append("Entity {\n\n");
        sb.append("    @Id\n    @GeneratedValue(strategy = GenerationType.IDENTITY)\n    private Long id;\n\n");
        for (FieldDefinition f : m.fields()) {
            if (f.type() == FieldType.ENUM) {
                sb.append("    @Enumerated(EnumType.STRING)\n");
            }
            sb.append("    @Column(name = \"").append(Naming.snake(f.name())).append('"');
            if (f.required()) {
                sb.append(", nullable = false");
            }
            if (f.unique()) {
                sb.append(", unique = true");
            }
            if (f.type() == FieldType.STRING && f.maxLength() != null) {
                sb.append(", length = ").append(f.maxLength());
            }
            if (f.type() == FieldType.DECIMAL) {
                sb.append(", precision = 19, scale = 4");
            }
            sb.append(")\n    private ").append(javaType(f)).append(' ').append(f.name()).append(";\n\n");
        }
        for (RelationDefinition r : m.relations()) {
            String target = r.targetEntity() + "Entity";
            switch (r.type()) {
                case MANY_TO_ONE -> sb.append("    @ManyToOne(fetch = FetchType.LAZY")
                        .append(r.required() ? ", optional = false" : "").append(")\n")
                        .append("    @JoinColumn(name = \"").append(ModelSupport.fkColumn(r)).append("\")\n")
                        .append("    private ").append(target).append(' ').append(r.name()).append(";\n\n");
                case ONE_TO_ONE -> sb.append("    @OneToOne(fetch = FetchType.LAZY")
                        .append(r.required() ? ", optional = false" : "").append(")\n")
                        .append("    @JoinColumn(name = \"").append(ModelSupport.fkColumn(r))
                        .append("\", unique = true)\n")
                        .append("    private ").append(target).append(' ').append(r.name()).append(";\n\n");
                case ONE_TO_MANY -> {
                    var back = model.backReference(m, r);
                    if (back.isPresent()) {
                        sb.append("    @OneToMany(mappedBy = \"").append(back.get().name()).append("\")\n");
                    } else {
                        sb.append("    @OneToMany\n    @JoinColumn(name = \"").append(ModelSupport.oneToManyColumn(m))
                                .append("\")\n");
                    }
                    sb.append("    private List<").append(target).append("> ").append(r.name())
                            .append(" = new ArrayList<>();\n\n");
                }
                case MANY_TO_MANY -> sb.append("    @ManyToMany\n    @JoinTable(name = \"")
                        .append(ModelSupport.joinTable(m, r)).append("\",\n")
                        .append("            joinColumns = @JoinColumn(name = \"")
                        .append(ModelSupport.joinOwnerColumn(m)).append("\"),\n")
                        .append("            inverseJoinColumns = @JoinColumn(name = \"")
                        .append(ModelSupport.joinTargetColumn(m, r)).append("\"))\n")
                        .append("    private Set<").append(target).append("> ").append(r.name())
                        .append(" = new HashSet<>();\n\n");
            }
        }
        sb.append("    @Column(name = \"created_at\", nullable = false, updatable = false)\n")
                .append("    private Instant createdAt;\n\n")
                .append("    @Column(name = \"updated_at\")\n    private Instant updatedAt;\n\n")
                .append("    @PrePersist\n    void onCreate() {\n        createdAt = Instant.now();\n")
                .append("        updatedAt = createdAt;\n    }\n\n")
                .append("    @PreUpdate\n    void onUpdate() {\n        updatedAt = Instant.now();\n    }\n}\n");
        return sb.toString();
    }

    private String repository(String pkg, EntityModel m) {
        return "package " + pkg + ".repository;\n\n"
                + "import " + pkg + ".entity." + m.name() + "Entity;\n"
                + "import org.springframework.data.jpa.repository.JpaRepository;\n\n"
                + "public interface " + m.name() + "Repository extends JpaRepository<" + m.name()
                + "Entity, Long> {\n}\n";
    }

    String request(ModelSupport model, String pkg, EntityModel m) {
        List<String> components = new ArrayList<>();
        for (FieldDefinition f : m.fields()) {
            StringBuilder c = new StringBuilder();
            boolean text = f.type().isText();
            if (f.required()) {
                c.append(text ? "@NotBlank " : "@NotNull ");
            }
            if (text && (f.minLength() != null || f.maxLength() != null)) {
                c.append("@Size(");
                List<String> parts = new ArrayList<>();
                if (f.minLength() != null) {
                    parts.add("min = " + f.minLength());
                }
                if (f.maxLength() != null) {
                    parts.add("max = " + f.maxLength());
                }
                c.append(String.join(", ", parts)).append(") ");
            } else if (f.type() == FieldType.STRING) {
                c.append("@Size(max = 255) ");
            }
            if (f.pattern() != null) {
                c.append("@Pattern(regexp = \"").append(ModelSupport.javaString(f.pattern())).append("\") ");
            }
            if (f.min() != null) {
                c.append("@DecimalMin(\"").append(f.min().toPlainString()).append("\") ");
            }
            if (f.max() != null) {
                c.append("@DecimalMax(\"").append(f.max().toPlainString()).append("\") ");
            }
            c.append(javaType(f)).append(' ').append(f.name());
            components.add(c.toString());
        }
        for (RelationDefinition r : ModelSupport.toOne(m)) {
            components.add((r.required() ? "@NotNull " : "") + "Long " + r.name() + "Id");
        }
        return "package " + pkg + ".dto.request;\n\n" + commonImports(pkg, model, true)
                + "import jakarta.validation.constraints.*;\n\n"
                + "public record " + m.name() + "Request(\n        "
                + (components.isEmpty() ? "" : String.join(",\n        ", components)) + ") {\n}\n";
    }

    String response(ModelSupport model, String pkg, EntityModel m) {
        List<String> components = new ArrayList<>();
        components.add("Long id");
        for (FieldDefinition f : m.fields()) {
            components.add(javaType(f) + " " + f.name());
        }
        for (RelationDefinition r : ModelSupport.toOne(m)) {
            components.add("Long " + r.name() + "Id");
        }
        components.add("Instant createdAt");
        components.add("Instant updatedAt");
        return "package " + pkg + ".dto.response;\n\n" + commonImports(pkg, model, true) + "\n"
                + "public record " + m.name() + "Response(\n        " + String.join(",\n        ", components)
                + ") {\n}\n";
    }

    private String mapper(String pkg, EntityModel m) {
        String n = m.name();
        StringBuilder args = new StringBuilder("e.getId()");
        StringBuilder apply = new StringBuilder();
        for (FieldDefinition f : m.fields()) {
            String cap = Naming.upperFirst(f.name());
            args.append(", e.get").append(cap).append("()");
            apply.append("        e.set").append(cap).append("(r.").append(f.name()).append("());\n");
        }
        for (RelationDefinition r : ModelSupport.toOne(m)) {
            String cap = Naming.upperFirst(r.name());
            args.append(", e.get").append(cap).append("() == null ? null : e.get").append(cap).append("().getId()");
        }
        args.append(", e.getCreatedAt(), e.getUpdatedAt()");
        return "package " + pkg + ".mapper;\n\n"
                + "import " + pkg + ".dto.request." + n + "Request;\n"
                + "import " + pkg + ".dto.response." + n + "Response;\n"
                + "import " + pkg + ".entity." + n + "Entity;\n"
                + "import org.springframework.stereotype.Component;\n\n"
                + "@Component\npublic class " + n + "Mapper {\n\n"
                + "    public " + n + "Response toResponse(" + n + "Entity e) {\n"
                + "        return new " + n + "Response(" + args + ");\n    }\n\n"
                + "    /** Copies scalar fields; relations are resolved by the service. */\n"
                + "    public void apply(" + n + "Request r, " + n + "Entity e) {\n" + apply + "    }\n}\n";
    }

    private String service(String pkg, EntityModel m) {
        String n = m.name();
        return "package " + pkg + ".service;\n\n"
                + "import " + pkg + ".dto.request." + n + "Request;\n"
                + "import " + pkg + ".dto.response." + n + "Response;\n"
                + "import org.springframework.data.domain.Page;\n"
                + "import org.springframework.data.domain.Pageable;\n\n"
                + "public interface " + n + "Service {\n\n"
                + "    Page<" + n + "Response> list(Pageable pageable);\n\n"
                + "    " + n + "Response get(Long id);\n\n"
                + "    " + n + "Response create(" + n + "Request request);\n\n"
                + "    " + n + "Response update(Long id, " + n + "Request request);\n\n"
                + "    void delete(Long id);\n}\n";
    }

    String serviceImpl(String pkg, EntityModel m) {
        String n = m.name();
        List<RelationDefinition> toOne = ModelSupport.toOne(m);
        List<String> targets = toOne.stream().map(RelationDefinition::targetEntity).distinct()
                .filter(t -> !t.equals(n)).toList();

        StringBuilder imports = new StringBuilder();
        imports.append("import ").append(pkg).append(".dto.request.").append(n).append("Request;\n")
                .append("import ").append(pkg).append(".dto.response.").append(n).append("Response;\n")
                .append("import ").append(pkg).append(".entity.").append(n).append("Entity;\n")
                .append("import ").append(pkg).append(".mapper.").append(n).append("Mapper;\n")
                .append("import ").append(pkg).append(".repository.").append(n).append("Repository;\n");
        for (String t : targets) {
            imports.append("import ").append(pkg).append(".repository.").append(t).append("Repository;\n");
        }
        imports.append("import ").append(pkg).append(".service.").append(n).append("Service;\n")
                .append("import org.springframework.data.domain.Page;\n")
                .append("import org.springframework.data.domain.Pageable;\n")
                .append("import org.springframework.http.HttpStatus;\n")
                .append("import org.springframework.stereotype.Service;\n")
                .append("import org.springframework.transaction.annotation.Transactional;\n")
                .append("import org.springframework.web.server.ResponseStatusException;\n");

        StringBuilder fields = new StringBuilder("    private final " + n + "Repository repository;\n"
                + "    private final " + n + "Mapper mapper;\n");
        StringBuilder params = new StringBuilder(n + "Repository repository, " + n + "Mapper mapper");
        StringBuilder assigns = new StringBuilder("        this.repository = repository;\n"
                + "        this.mapper = mapper;\n");
        for (String t : targets) {
            String v = Naming.lowerFirst(t) + "Repository";
            fields.append("    private final ").append(t).append("Repository ").append(v).append(";\n");
            params.append(", ").append(t).append("Repository ").append(v);
            assigns.append("        this.").append(v).append(" = ").append(v).append(";\n");
        }

        StringBuilder relations = new StringBuilder();
        for (RelationDefinition r : toOne) {
            String repo = r.targetEntity().equals(n) ? "repository" : Naming.lowerFirst(r.targetEntity()) + "Repository";
            String cap = Naming.upperFirst(r.name());
            relations.append("        e.set").append(cap).append("(r.").append(r.name()).append("Id() == null ? null\n")
                    .append("                : ").append(repo).append(".findById(r.").append(r.name())
                    .append("Id()).orElseThrow(() -> notFound(\"").append(r.targetEntity()).append("\", r.")
                    .append(r.name()).append("Id())));\n");
        }

        return "package " + pkg + ".service.impl;\n\n" + imports + "\n"
                + "@Service\n@Transactional\npublic class " + n + "ServiceImpl implements " + n + "Service {\n\n"
                + fields + "\n"
                + "    public " + n + "ServiceImpl(" + params + ") {\n" + assigns + "    }\n\n"
                + "    @Override\n    @Transactional(readOnly = true)\n"
                + "    public Page<" + n + "Response> list(Pageable pageable) {\n"
                + "        return repository.findAll(pageable).map(mapper::toResponse);\n    }\n\n"
                + "    @Override\n    @Transactional(readOnly = true)\n"
                + "    public " + n + "Response get(Long id) {\n"
                + "        return mapper.toResponse(find(id));\n    }\n\n"
                + "    @Override\n    public " + n + "Response create(" + n + "Request r) {\n"
                + "        " + n + "Entity e = new " + n + "Entity();\n"
                + "        apply(r, e);\n"
                + "        return mapper.toResponse(repository.save(e));\n    }\n\n"
                + "    @Override\n    public " + n + "Response update(Long id, " + n + "Request r) {\n"
                + "        " + n + "Entity e = find(id);\n"
                + "        apply(r, e);\n"
                + "        return mapper.toResponse(repository.save(e));\n    }\n\n"
                + "    @Override\n    public void delete(Long id) {\n"
                + "        repository.delete(find(id));\n    }\n\n"
                + "    private void apply(" + n + "Request r, " + n + "Entity e) {\n"
                + "        mapper.apply(r, e);\n" + relations + "    }\n\n"
                + "    private " + n + "Entity find(Long id) {\n"
                + "        return repository.findById(id).orElseThrow(() -> notFound(\"" + n + "\", id));\n    }\n\n"
                + "    private static ResponseStatusException notFound(String what, Long id) {\n"
                + "        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + \" not found: \" + id);\n"
                + "    }\n}\n";
    }

    String controller(String pkg, EntityModel m) {
        String n = m.name();
        String path = ModelSupport.apiPath(m);
        return "package " + pkg + ".controller;\n\n"
                + "import " + pkg + ".dto.request." + n + "Request;\n"
                + "import " + pkg + ".dto.response." + n + "Response;\n"
                + "import " + pkg + ".service." + n + "Service;\n"
                + "import jakarta.validation.Valid;\n"
                + "import org.springframework.data.domain.Page;\n"
                + "import org.springframework.data.domain.Pageable;\n"
                + "import org.springframework.http.HttpStatus;\n"
                + "import org.springframework.http.ResponseEntity;\n"
                + "import org.springframework.web.bind.annotation.*;\n\n"
                + "import java.net.URI;\n\n"
                + "@RestController\n@RequestMapping(\"" + path + "\")\n"
                + "public class " + n + "Controller {\n\n"
                + "    private final " + n + "Service service;\n\n"
                + "    public " + n + "Controller(" + n + "Service service) {\n"
                + "        this.service = service;\n    }\n\n"
                + "    @GetMapping\n    public Page<" + n + "Response> list(Pageable pageable) {\n"
                + "        return service.list(pageable);\n    }\n\n"
                + "    @GetMapping(\"/{id}\")\n    public " + n + "Response get(@PathVariable Long id) {\n"
                + "        return service.get(id);\n    }\n\n"
                + "    @PostMapping\n    public ResponseEntity<" + n + "Response> create(@Valid @RequestBody " + n
                + "Request request) {\n"
                + "        " + n + "Response created = service.create(request);\n"
                + "        return ResponseEntity.created(URI.create(\"" + path + "/\" + created.id())).body(created);\n"
                + "    }\n\n"
                + "    @PutMapping(\"/{id}\")\n    public " + n + "Response update(@PathVariable Long id, "
                + "@Valid @RequestBody " + n + "Request request) {\n"
                + "        return service.update(id, request);\n    }\n\n"
                + "    @DeleteMapping(\"/{id}\")\n    @ResponseStatus(HttpStatus.NO_CONTENT)\n"
                + "    public void delete(@PathVariable Long id) {\n"
                + "        service.delete(id);\n    }\n}\n";
    }

    static boolean hasManyToMany(EntityModel m) {
        return m.relations().stream().anyMatch(r -> r.type() == RelationType.MANY_TO_MANY);
    }
}
