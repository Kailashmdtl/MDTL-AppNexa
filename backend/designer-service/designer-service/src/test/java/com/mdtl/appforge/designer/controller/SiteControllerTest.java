package com.mdtl.appforge.designer.controller;

import com.mdtl.appforge.designer.dto.response.SiteResponse;
import com.mdtl.appforge.designer.exception.GlobalExceptionHandler;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.service.SiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SiteControllerTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private SiteService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(SiteService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new SiteController(service), new DesignerCatalogController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void getSiteByApp() throws Exception {
        when(service.getOrCreate("t1", 5L)).thenReturn(site());

        mvc.perform(get("/api/v1/designer/sites/by-app/5").header("X-Tenant-Id", "t1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.siteName").value("Shop"))
                .andExpect(jsonPath("$.theme.colors.primary").value("#000"))
                .andExpect(jsonPath("$.menus[0].id").value("main"));
    }

    @Test
    void putSiteValidatesDomainAndPassesBody() throws Exception {
        mvc.perform(put("/api/v1/designer/sites/by-app/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customDomain\":\"not a domain\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.customDomain").exists());

        when(service.update(eq("default"), eq(5L), any())).thenReturn(site());
        mvc.perform(put("/api/v1/designer/sites/by-app/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"siteName\":\"Shop\",\"customDomain\":\"www.shop.com\",\"theme\":{\"radius\":\"4px\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        verify(service).update(eq("default"), eq(5L), argThat(r -> "www.shop.com".equals(r.customDomain())
                && "4px".equals(r.theme().path("radius").asString())));
    }

    @Test
    void invalidSiteIs400() throws Exception {
        when(service.update(eq("default"), eq(5L), any())).thenThrow(new InvalidDesignException(
                "Site settings are invalid", Map.of("menus", "must be an array")));
        mvc.perform(put("/api/v1/designer/sites/by-app/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menus\":{}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.menus").value("must be an array"));
    }

    @Test
    void themesAndSectionsCatalog() throws Exception {
        mvc.perform(get("/api/v1/designer/themes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].theme.colors.primary").exists())
                .andExpect(jsonPath("$[0].theme.fonts.heading").exists());
        mvc.perform(get("/api/v1/designer/sections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].key").value("hero"))
                .andExpect(jsonPath("$[0].layout.type").value("hero"))
                .andExpect(jsonPath("$[0].layout.children").isArray());
        mvc.perform(get("/api/v1/designer/components"))
                .andExpect(jsonPath("$[?(@.type=='collectionRepeater')].container").value(true));
    }

    private SiteResponse site() {
        return new SiteResponse(1L, "t1", 5L, "Shop", json.readTree("{\"colors\":{\"primary\":\"#000\"}}"),
                null, null, json.readTree("[{\"id\":\"main\",\"label\":\"Main\",\"items\":[]}]"), null, null,
                null, null, null, "u1", null, null, null);
    }
}
