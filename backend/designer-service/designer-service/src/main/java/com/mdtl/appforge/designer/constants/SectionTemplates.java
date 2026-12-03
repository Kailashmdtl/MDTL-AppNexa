package com.mdtl.appforge.designer.constants;

import com.mdtl.appforge.designer.dto.response.SectionTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Built-in page sections served by GET /api/v1/designer/sections. Each layout is a node tree
 * {id,type,props,styles,events,children} using catalog widget types only. Node ids are unique inside a section;
 * the designer re-ids nodes when it inserts a section into a page.
 */
public final class SectionTemplates {

    public static final List<SectionTemplate> SECTIONS = List.of(
            new SectionTemplate("hero", "Hero", "intro", "Large headline with call-to-action",
                    node("hero-root", "hero", props("title", "Build something great",
                                    "subtitle", "A short sentence that explains what you offer.",
                                    "ctaText", "Get started", "ctaLink", "#contact", "backgroundImage", "",
                                    "align", "center"),
                            styles("padding", "80px 24px", "textAlign", "center"))),
            new SectionTemplate("features", "Features grid", "content", "Three features with icons",
                    node("features-root", "container", props("direction", "column", "gap", 24),
                            styles("padding", "64px 24px"),
                            node("features-title", "heading", props("text", "Features", "level", 2), styles()),
                            node("features-grid", "container", props("direction", "row", "gap", 24, "wrap", true),
                                    styles(),
                                    feature("features-1", "zap", "Fast", "Pages load in a blink."),
                                    feature("features-2", "shield", "Secure", "Your data stays safe."),
                                    feature("features-3", "smile", "Simple", "Anyone can edit the site.")))),
            new SectionTemplate("testimonials", "Testimonials", "social-proof", "Customer quotes",
                    node("testimonials-root", "container", props("direction", "column", "gap", 24),
                            styles("padding", "64px 24px"),
                            node("testimonials-title", "heading", props("text", "What customers say", "level", 2),
                                    styles()),
                            node("testimonials-row", "container", props("direction", "row", "gap", 24), styles(),
                                    quote("testimonials-1", "\"Great service and support.\"", "Alex, Designer"),
                                    quote("testimonials-2", "\"We launched in a single day.\"", "Sam, Founder")))),
            new SectionTemplate("pricing", "Pricing", "commerce", "Three pricing plans",
                    node("pricing-root", "container", props("direction", "column", "gap", 24),
                            styles("padding", "64px 24px"),
                            node("pricing-title", "heading", props("text", "Pricing", "level", 2), styles()),
                            node("pricing-row", "container", props("direction", "row", "gap", 24), styles(),
                                    plan("pricing-1", "Basic", "Free"),
                                    plan("pricing-2", "Pro", "$19 / month"),
                                    plan("pricing-3", "Business", "$49 / month")))),
            new SectionTemplate("gallery", "Gallery", "media", "Image gallery grid",
                    node("gallery-root", "container", props("direction", "column", "gap", 16),
                            styles("padding", "48px 24px"),
                            node("gallery-title", "heading", props("text", "Gallery", "level", 2), styles()),
                            node("gallery-grid", "gallery", props("images", List.of(), "columns", 3), styles()))),
            new SectionTemplate("contact", "Contact", "forms", "Contact form with map",
                    node("contact-root", "container", props("direction", "row", "gap", 24),
                            styles("padding", "64px 24px"),
                            node("contact-form", "form", props("formId", "", "submitText", "Send"), styles(),
                                    node("contact-name", "input", props("label", "Name", "placeholder", "",
                                            "inputType", "text", "value", ""), styles()),
                                    node("contact-email", "input", props("label", "Email", "placeholder", "",
                                            "inputType", "email", "value", ""), styles())),
                            node("contact-map", "map", props("url", "", "height", 300), styles()))),
            new SectionTemplate("team", "Team", "about", "Team members",
                    node("team-root", "container", props("direction", "column", "gap", 24),
                            styles("padding", "64px 24px"),
                            node("team-title", "heading", props("text", "Our team", "level", 2), styles()),
                            node("team-row", "container", props("direction", "row", "gap", 24), styles(),
                                    member("team-1", "Jane Doe", "CEO"),
                                    member("team-2", "John Roe", "CTO")))),
            new SectionTemplate("faq", "FAQ", "content", "Frequently asked questions",
                    node("faq-root", "container", props("direction", "column", "gap", 16),
                            styles("padding", "64px 24px"),
                            node("faq-title", "heading", props("text", "Frequently asked questions", "level", 2),
                                    styles()),
                            node("faq-q1", "heading", props("text", "How do I start?", "level", 4), styles()),
                            node("faq-a1", "text", props("text", "Create an account and pick a template."), styles()),
                            node("faq-q2", "heading", props("text", "Can I cancel any time?", "level", 4), styles()),
                            node("faq-a2", "text", props("text", "Yes, there is no lock-in."), styles()))),
            new SectionTemplate("cta", "Call to action", "intro", "Banner with one button",
                    node("cta-root", "container", props("direction", "column", "gap", 16),
                            styles("padding", "48px 24px", "textAlign", "center"),
                            node("cta-title", "heading", props("text", "Ready to begin?", "level", 2), styles()),
                            node("cta-button", "button", props("text", "Sign up now", "variant", "primary",
                                    "disabled", false), styles()))),
            new SectionTemplate("footer", "Footer", "footer", "Site footer with links and social icons",
                    footerTree("footer")));

    private SectionTemplates() {
    }

    /** Default site header: logo text + navbar bound to the main menu + login button. */
    public static Map<String, Object> headerTree() {
        return node("header-root", "container", props("direction", "row", "gap", 16, "align", "center"),
                styles("padding", "12px 24px", "justifyContent", "space-between"),
                node("header-brand", "heading", props("text", "My site", "level", 3), styles()),
                node("header-nav", "navbar", props("menuId", "main", "orientation", "horizontal"), styles()),
                node("header-login", "loginButton", props("loginText", "Log in", "logoutText", "Log out"),
                        styles()));
    }

    /** Footer tree; the prefix keeps ids unique (section template vs. site default). */
    public static Map<String, Object> footerTree(String prefix) {
        return node(prefix + "-root", "container", props("direction", "column", "gap", 12),
                styles("padding", "32px 24px", "textAlign", "center"),
                node(prefix + "-social", "socialLinks", props("links", List.of(
                        Map.of("network", "facebook", "url", ""),
                        Map.of("network", "linkedin", "url", ""))), styles()),
                node(prefix + "-copy", "text", props("text", "(c) My site. All rights reserved."), styles()));
    }

    private static Map<String, Object> feature(String id, String icon, String title, String text) {
        return node(id, "container", props("direction", "column", "gap", 8), styles("flex", "1"),
                node(id + "-icon", "icon", props("name", icon, "size", 32), styles()),
                node(id + "-title", "heading", props("text", title, "level", 3), styles()),
                node(id + "-text", "text", props("text", text), styles()));
    }

    private static Map<String, Object> quote(String id, String text, String author) {
        return node(id, "container", props("direction", "column", "gap", 8), styles("flex", "1"),
                node(id + "-text", "text", props("text", text), styles("fontStyle", "italic")),
                node(id + "-author", "text", props("text", author), styles("fontWeight", "bold")));
    }

    private static Map<String, Object> plan(String id, String name, String price) {
        return node(id, "container", props("direction", "column", "gap", 8), styles("flex", "1",
                        "border", "1px solid #ddd", "padding", "24px"),
                node(id + "-name", "heading", props("text", name, "level", 3), styles()),
                node(id + "-price", "text", props("text", price), styles("fontSize", "24px")),
                node(id + "-button", "button", props("text", "Choose", "variant", "primary", "disabled", false),
                        styles()));
    }

    private static Map<String, Object> member(String id, String name, String role) {
        return node(id, "container", props("direction", "column", "gap", 8), styles("flex", "1"),
                node(id + "-photo", "image", props("src", "", "alt", name), styles("maxWidth", "100%")),
                node(id + "-name", "heading", props("text", name, "level", 4), styles()),
                node(id + "-role", "text", props("text", role), styles()));
    }

    @SafeVarargs
    static Map<String, Object> node(String id, String type, Map<String, Object> props, Map<String, Object> styles,
                                    Map<String, Object>... children) {
        Map<String, Object> n = new LinkedHashMap<>();
        n.put("id", id);
        n.put("type", type);
        n.put("props", props);
        n.put("styles", styles);
        n.put("events", Map.of());
        n.put("children", new ArrayList<>(Arrays.asList(children)));
        return n;
    }

    static Map<String, Object> props(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    static Map<String, Object> styles(Object... kv) {
        return props(kv);
    }
}
