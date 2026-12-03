package com.mdtl.appforge.template.service.generator;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;
import com.mdtl.appforge.template.dto.response.GeneratedFile;
import com.mdtl.appforge.template.mapper.JsonSupport;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Designer page JSON (table page + form page) and a Form.io-style form schema per entity. */
@Component
public class DesignerGenerator {

    public static final String PAGES = "designer/pages/";
    public static final String FORMS = "designer/forms/";

    public List<GeneratedFile> generate(ModelSupport model) {
        List<GeneratedFile> files = new ArrayList<>();
        for (EntityModel m : model.entities()) {
            String k = Naming.kebab(m.name());
            files.add(new GeneratedFile(PAGES + k + "-list.page.json", "designer", JsonSupport.pretty(listPage(m))));
            files.add(new GeneratedFile(PAGES + k + "-form.page.json", "designer", JsonSupport.pretty(formPage(m))));
            files.add(new GeneratedFile(FORMS + k + ".form.json", "form", JsonSupport.pretty(formSchema(model, m))));
        }
        return files;
    }

    Map<String, Object> listPage(EntityModel m) {
        String k = Naming.kebab(m.name());
        List<Object> columns = new ArrayList<>();
        columns.add(Map.of("field", "id", "header", "ID", "sortable", true));
        for (FieldDefinition f : m.fields()) {
            if (f.type() != FieldType.TEXT) {
                columns.add(map("field", f.name(), "header", Naming.label(f.name()), "sortable", true,
                        "format", f.type().name().toLowerCase()));
            }
        }
        for (RelationDefinition r : ModelSupport.toOne(m)) {
            columns.add(map("field", r.name() + "Id", "header", Naming.label(r.name()), "sortable", false));
        }
        Map<String, Object> table = map("id", k + "-table", "type", "table",
                "datasource", map("type", "rest", "method", "GET", "url", ModelSupport.apiPath(m),
                        "pagination", "server"),
                "pageSize", 20, "columns", columns,
                "rowActions", List.of(
                        map("label", "Edit", "action", "navigate", "target", k + "-form", "params", Map.of("id", "{{row.id}}")),
                        map("label", "Delete", "action", "rest", "method", "DELETE",
                                "url", ModelSupport.apiPath(m) + "/{{row.id}}", "confirm", true)));
        Map<String, Object> toolbar = map("id", k + "-toolbar", "type", "toolbar", "children", List.of(
                map("type", "heading", "text", Naming.label(Naming.plural(m.name()))),
                map("type", "button", "label", "New " + Naming.label(m.name()), "action", "navigate",
                        "target", k + "-form")));
        return map("type", "page", "name", k + "-list", "title", Naming.label(Naming.plural(m.name())),
                "route", "/" + Naming.kebab(Naming.plural(m.name())), "layout", "single-column",
                "widgets", List.of(toolbar, table));
    }

    Map<String, Object> formPage(EntityModel m) {
        String k = Naming.kebab(m.name());
        Map<String, Object> form = map("id", k + "-form", "type", "form", "formRef", FORMS + k + ".form.json",
                "load", map("type", "rest", "method", "GET", "url", ModelSupport.apiPath(m) + "/{{params.id}}",
                        "when", "{{params.id}}"),
                "submit", map("type", "rest", "method", "{{params.id ? 'PUT' : 'POST'}}",
                        "url", ModelSupport.apiPath(m) + "{{params.id ? '/' + params.id : ''}}",
                        "onSuccess", map("action", "navigate", "target", k + "-list")));
        return map("type", "page", "name", k + "-form", "title", Naming.label(m.name()),
                "route", "/" + Naming.kebab(Naming.plural(m.name())) + "/:id", "layout", "single-column",
                "widgets", List.of(map("type", "heading", "text", Naming.label(m.name())), form));
    }

    Map<String, Object> formSchema(ModelSupport model, EntityModel m) {
        List<Object> components = new ArrayList<>();
        for (FieldDefinition f : m.fields()) {
            components.add(component(f));
        }
        for (RelationDefinition r : ModelSupport.toOne(m)) {
            EntityModel target = model.entity(r.targetEntity());
            Map<String, Object> validate = new LinkedHashMap<>();
            validate.put("required", r.required());
            components.add(map("type", "select", "key", r.name() + "Id", "label", Naming.label(r.name()),
                    "input", true, "dataSrc", "url",
                    "data", map("url", ModelSupport.apiPath(target) + "?size=100"),
                    "selectValues", "content", "valueProperty", "id",
                    "template", "<span>{{ item." + labelField(target) + " }}</span>", "validate", validate));
        }
        components.add(map("type", "button", "key", "submit", "label", "Save", "action", "submit",
                "theme", "primary", "input", true));
        return map("display", "form", "title", Naming.label(m.name()), "name", Naming.lowerFirst(m.name()),
                "path", Naming.kebab(m.name()), "components", components);
    }

    private static Map<String, Object> component(FieldDefinition f) {
        Map<String, Object> c = new LinkedHashMap<>();
        String type = switch (f.type()) {
            case STRING -> "textfield";
            case TEXT -> "textarea";
            case INTEGER, LONG, DECIMAL -> "number";
            case BOOLEAN -> "checkbox";
            case DATE, DATETIME -> "datetime";
            case ENUM -> "select";
        };
        c.put("type", type);
        c.put("key", f.name());
        c.put("label", Naming.label(f.name()));
        c.put("input", true);
        if (f.type() == FieldType.DATE) {
            c.put("enableTime", false);
            c.put("format", "yyyy-MM-dd");
        }
        if (f.type() == FieldType.INTEGER || f.type() == FieldType.LONG) {
            c.put("decimalLimit", 0);
        }
        if (f.type() == FieldType.ENUM) {
            List<Object> values = new ArrayList<>();
            for (String v : f.enumValues() == null ? List.<String>of() : f.enumValues()) {
                values.add(map("label", Naming.label(v.toLowerCase()), "value", v));
            }
            c.put("data", Map.of("values", values));
        }
        Map<String, Object> validate = new LinkedHashMap<>();
        validate.put("required", f.required());
        if (f.minLength() != null) {
            validate.put("minLength", f.minLength());
        }
        if (f.maxLength() != null) {
            validate.put("maxLength", f.maxLength());
        }
        if (f.pattern() != null) {
            validate.put("pattern", f.pattern());
        }
        if (f.min() != null) {
            validate.put("min", f.min());
        }
        if (f.max() != null) {
            validate.put("max", f.max());
        }
        c.put("validate", validate);
        if (f.unique()) {
            c.put("unique", true);
        }
        return c;
    }

    private static String labelField(EntityModel target) {
        return target.fields().stream().filter(f -> f.type() == FieldType.STRING).map(FieldDefinition::name)
                .findFirst().orElse("id");
    }

    /** Ordered map from key/value pairs. */
    static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
