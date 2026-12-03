package com.mdtl.appforge.designer.controller;

import com.mdtl.appforge.designer.constants.ApiPaths;
import com.mdtl.appforge.designer.constants.FormComponentTypes;
import com.mdtl.appforge.designer.constants.SectionTemplates;
import com.mdtl.appforge.designer.constants.ThemePresets;
import com.mdtl.appforge.designer.constants.WidgetCatalog;
import com.mdtl.appforge.designer.dto.response.ComponentDefinition;
import com.mdtl.appforge.designer.dto.response.SectionTemplate;
import com.mdtl.appforge.designer.dto.response.ThemePreset;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.DESIGNER)
@Tag(name = "Designer catalog")
public class DesignerCatalogController {

    @GetMapping("/components")
    @Operation(summary = "Widget palette for the page designer, with default props")
    public List<ComponentDefinition> components() {
        return WidgetCatalog.WIDGETS;
    }

    @GetMapping("/form-components")
    @Operation(summary = "Component types allowed in a form schema")
    public List<String> formComponents() {
        return FormComponentTypes.ALL;
    }

    @GetMapping("/themes")
    @Operation(summary = "Built-in site theme presets")
    public List<ThemePreset> themes() {
        return ThemePresets.PRESETS;
    }

    @GetMapping("/sections")
    @Operation(summary = "Built-in page section templates (ready layout node trees)")
    public List<SectionTemplate> sections() {
        return SectionTemplates.SECTIONS;
    }
}
