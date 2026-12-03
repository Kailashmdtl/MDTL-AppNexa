package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.dto.response.MemberAuthResponse;
import com.mdtl.appforge.runtime.dto.response.MemberResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.dto.response.PublicSiteResponse;
import com.mdtl.appforge.runtime.exception.GlobalExceptionHandler;
import com.mdtl.appforge.runtime.exception.PublicAccessException;
import com.mdtl.appforge.runtime.exception.RecordValidationException;
import com.mdtl.appforge.runtime.service.CollectionService;
import com.mdtl.appforge.runtime.service.PublicSiteService;
import com.mdtl.appforge.runtime.service.SiteMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SiteControllersTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private PublicSiteService sites;
    private SiteMemberService members;
    private CollectionService collections;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        sites = mock(PublicSiteService.class);
        members = mock(SiteMemberService.class);
        collections = mock(CollectionService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new PublicSiteController(sites, members),
                        new SiteMemberController(members), new CollectionController(collections))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void publicSiteReturnsSnapshotAndSite() throws Exception {
        when(sites.site("default", "shop", null)).thenReturn(new PublicSiteResponse(5L, "shop", 3L, 2, Instant.now(),
                json.readTree("{\"siteName\":\"Shop\"}"), json.readTree("{\"pages\":[],\"forms\":[]}")));
        mvc.perform(get("/api/v1/public/sites/shop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.site.siteName").value("Shop"))
                .andExpect(jsonPath("$.snapshot.forms").isArray())
                .andExpect(jsonPath("$.applicationId").value(5));
    }

    @Test
    void itemsPassFilterSortAndToken() throws Exception {
        when(sites.items("default", "shop", "posts", "tag:x", "-views", 1, 5, "Bearer m"))
                .thenReturn(new PageResponse<>(List.of(new PublicItemResponse(1L, Map.of("title", "Hi"), null, null)),
                        1, 5, 6, 2));
        mvc.perform(get("/api/v1/public/sites/shop/collections/posts/items")
                        .param("filter", "tag:x").param("sort", "-views").param("page", "1").param("size", "5")
                        .header("Authorization", "Bearer m"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].data.title").value("Hi"))
                .andExpect(jsonPath("$.totalElements").value(6));
    }

    @Test
    void forbiddenCollectionIs403ApiError() throws Exception {
        when(sites.itemBySlug("default", "shop", "posts", "a", null))
                .thenThrow(PublicAccessException.forbidden("This collection is not public"));
        mvc.perform(get("/api/v1/public/sites/shop/collections/posts/items/by-slug/a"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("This collection is not public"));
    }

    @Test
    void signupValidatesAndReturns201WithToken() throws Exception {
        mvc.perform(post("/api/v1/public/sites/shop/members/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bad\",\"password\":\"1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        when(members.signup(eq("default"), eq("shop"), any(), any())).thenReturn(new MemberAuthResponse("tok",
                "Bearer", Instant.now(), member()));
        mvc.perform(post("/api/v1/public/sites/shop/members/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@b.co\",\"password\":\"secret123\",\"displayName\":\"Ann\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("tok"))
                .andExpect(jsonPath("$.member.email").value("a@b.co"))
                .andExpect(jsonPath("$.member.passwordHash").doesNotExist());
    }

    @Test
    void loginRateLimitIs429WithRetryAfter() throws Exception {
        when(members.login(eq("default"), eq("shop"), any(), any()))
                .thenThrow(PublicAccessException.tooManyRequests("Too many attempts, try again in a minute"));
        mvc.perform(post("/api/v1/public/sites/shop/members/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@b.co\",\"password\":\"x\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void meAcceptsGetAndPostAndNeedsToken() throws Exception {
        when(members.me("default", "shop", "Bearer t")).thenReturn(member());
        when(members.me("default", "shop", null)).thenThrow(PublicAccessException.unauthorized("Member login required"));
        mvc.perform(post("/api/v1/public/sites/shop/members/me").header("Authorization", "Bearer t"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(9));
        mvc.perform(get("/api/v1/public/sites/shop/members/me").header("Authorization", "Bearer t"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/public/sites/shop/members/me"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void formSubmitRecordValidationIs422() throws Exception {
        when(sites.submitForm(eq("default"), eq("shop"), eq("contact"), any(), isNull()))
                .thenThrow(new RecordValidationException("Record does not match the collection fields",
                        Map.of("email", "is required")));
        mvc.perform(post("/api/v1/public/sites/shop/forms/contact/submit").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{}}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.fieldErrors.email").value("is required"));
    }

    @Test
    void adminMembersListAndStatus() throws Exception {
        when(members.list(eq("t1"), eq(5L), eq("ann"), any())).thenReturn(new PageResponse<>(List.of(member()),
                0, 20, 1, 1));
        mvc.perform(get("/api/v1/runtime/apps/5/members").param("search", "ann").header("X-Tenant-Id", "t1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].status").value("ACTIVE"));

        mvc.perform(patch("/api/v1/runtime/apps/5/members/9/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"NOPE\"}"))
                .andExpect(status().isBadRequest());
        when(members.changeStatus(eq("default"), eq(5L), eq(9L), any())).thenReturn(member());
        mvc.perform(patch("/api/v1/runtime/apps/5/members/9/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"BLOCKED\"}"))
                .andExpect(status().isOk());
        verify(members).changeStatus(eq("default"), eq(5L), eq(9L),
                argThat(r -> r.status().name().equals("BLOCKED")));
    }

    @Test
    void collectionsCrud() throws Exception {
        CollectionResponse c = new CollectionResponse(1L, 5L, "posts", "Posts",
                List.of(new CollectionResponse.FieldDef("title", "Title", "TEXT", true, false)),
                new CollectionResponse.Permissions("ANYONE", "ADMIN"), null, null, null);
        when(collections.create(eq("default"), eq(5L), any())).thenReturn(c);
        mvc.perform(post("/api/v1/runtime/apps/5/cms/collections").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"key\":\"posts\",\"name\":\"Posts\",\"fields\":[{\"key\":\"title\",\"type\":\"TEXT\",\"required\":true}]}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/runtime/apps/5/cms/collections/posts"))
                .andExpect(jsonPath("$.fields[0].type").value("TEXT"))
                .andExpect(jsonPath("$.permissions.read").value("ANYONE"));
        mvc.perform(post("/api/v1/runtime/apps/5/cms/collections").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"key\":\"posts\",\"name\":\"Posts\",\"fields\":[{\"key\":\"t\",\"type\":\"BLOB\"}]}"))
                .andExpect(status().isBadRequest());
        when(collections.list("default", 5L)).thenReturn(List.of(c));
        mvc.perform(get("/api/v1/runtime/apps/5/cms/collections")).andExpect(jsonPath("$[0].key").value("posts"));
        mvc.perform(delete("/api/v1/runtime/apps/5/cms/collections/posts")).andExpect(status().isNoContent());
        verify(collections).delete("default", 5L, "posts");
    }

    private static MemberResponse member() {
        return new MemberResponse(9L, 5L, "a@b.co", "Ann", "ACTIVE", List.of("MEMBER"), null, null);
    }
}
