package com.mdtl.appforge.designer.constants;

import com.mdtl.appforge.designer.dto.response.ComponentDefinition;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** The designer palette: widget types the canvas can place, with default props. */
public final class WidgetCatalog {

    private static final List<String> CLICK = List.of("onClick");
    private static final List<String> CHANGE = List.of("onChange", "onBlur");

    public static final List<ComponentDefinition> WIDGETS = List.of(
            new ComponentDefinition("container", "Container", "layout", "square", true,
                    Map.of("direction", "column", "gap", 8), Map.of("padding", "8px"), List.of()),
            new ComponentDefinition("text", "Text", "basic", "type", false,
                    Map.of("text", "Text"), Map.of(), List.of()),
            new ComponentDefinition("heading", "Heading", "basic", "heading", false,
                    Map.of("text", "Heading", "level", 2), Map.of(), List.of()),
            new ComponentDefinition("image", "Image", "basic", "image", false,
                    Map.of("src", "", "alt", "Image"), Map.of("maxWidth", "100%"), CLICK),
            new ComponentDefinition("button", "Button", "basic", "mouse-pointer", false,
                    Map.of("text", "Button", "variant", "primary", "disabled", false), Map.of(), CLICK),
            new ComponentDefinition("input", "Input", "input", "edit", false,
                    Map.of("label", "Input", "placeholder", "", "inputType", "text", "value", ""), Map.of(), CHANGE),
            new ComponentDefinition("select", "Select", "input", "list", false,
                    Map.of("label", "Select", "options", List.of(Map.of("label", "Option 1", "value", "1"))),
                    Map.of(), CHANGE),
            new ComponentDefinition("table", "Table", "data", "table", false,
                    Map.of("columns", List.of(Map.of("key", "id", "title", "ID")), "data", "", "pageSize", 10),
                    Map.of(), List.of("onRowClick", "onPageChange")),
            new ComponentDefinition("chart", "Chart", "data", "bar-chart", false,
                    Map.of("chartType", "bar", "data", "", "xField", "", "yField", ""), Map.of("height", "300px"),
                    List.of("onPointClick")),
            new ComponentDefinition("form", "Form", "input", "file-text", true,
                    Map.of("formId", "", "submitText", "Submit"), Map.of(), List.of("onSubmit")),
            new ComponentDefinition("modal", "Modal", "layout", "maximize", true,
                    Map.of("title", "Modal", "open", false), Map.of(), List.of("onClose")),
            new ComponentDefinition("tabs", "Tabs", "layout", "folder", true,
                    Map.of("tabs", List.of("Tab 1", "Tab 2"), "activeTab", 0), Map.of(), List.of("onTabChange")),
            new ComponentDefinition("list", "List", "data", "list-ul", true,
                    Map.of("data", "", "itemKey", "id"), Map.of(), List.of("onItemClick")),
            new ComponentDefinition("divider", "Divider", "layout", "minus", false,
                    Map.of(), Map.of("margin", "8px 0"), List.of()),
            // Website (Phase W1) widgets
            new ComponentDefinition("navbar", "Navigation bar", "site", "menu", false,
                    Map.of("menuId", "main", "orientation", "horizontal"), Map.of(), List.of()),
            new ComponentDefinition("hero", "Hero", "site", "star", true,
                    Map.of("title", "Headline", "subtitle", "", "ctaText", "Get started", "ctaLink", "",
                            "backgroundImage", "", "align", "center"),
                    Map.of("padding", "80px 24px"), CLICK),
            new ComponentDefinition("gallery", "Gallery", "media", "images", false,
                    Map.of("images", List.of(), "columns", 3), Map.of(), List.of("onImageClick")),
            new ComponentDefinition("video", "Video", "media", "video", false,
                    Map.of("url", "", "autoplay", false, "controls", true), Map.of("height", "360px"), List.of()),
            new ComponentDefinition("map", "Map", "media", "map", false,
                    Map.of("url", "", "height", 300), Map.of(), List.of()),
            new ComponentDefinition("socialLinks", "Social links", "site", "share", false,
                    Map.of("links", List.of(Map.of("network", "facebook", "url", ""))), Map.of(), List.of()),
            new ComponentDefinition("spacer", "Spacer", "layout", "move-vertical", false,
                    Map.of("height", 32), Map.of(), List.of()),
            new ComponentDefinition("icon", "Icon", "basic", "smile", false,
                    Map.of("name", "star", "size", 24), Map.of(), CLICK),
            new ComponentDefinition("richText", "Rich text", "basic", "align-left", false,
                    Map.of("text", "Rich text"), Map.of(), List.of()),
            new ComponentDefinition("collectionRepeater", "Collection repeater", "data", "repeat", true,
                    Map.of("collectionKey", "", "pageSize", 10, "filter", "", "sort", "", "itemLink", ""),
                    Map.of(), List.of("onItemClick")),
            new ComponentDefinition("loginButton", "Login button", "site", "log-in", false,
                    Map.of("loginText", "Log in", "logoutText", "Log out"), Map.of(), List.of()),
            new ComponentDefinition("memberContainer", "Member-only container", "site", "lock", true,
                    Map.of("fallbackText", "Please log in to see this content."), Map.of(), List.of()));

    public static final Set<String> TYPES = WIDGETS.stream().map(ComponentDefinition::type)
            .collect(Collectors.toUnmodifiableSet());

    private WidgetCatalog() {
    }
}
