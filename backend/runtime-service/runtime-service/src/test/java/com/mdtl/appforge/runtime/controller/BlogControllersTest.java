package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.dto.request.BlogRequests;
import com.mdtl.appforge.runtime.dto.response.BlogSetupResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.exception.GlobalExceptionHandler;
import com.mdtl.appforge.runtime.exception.PublicAccessException;
import com.mdtl.appforge.runtime.service.BlogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BlogControllersTest {

    private BlogService blog;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        blog = mock(BlogService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new BlogController(blog), new PublicBlogController(blog))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void setupReturnsCreatedAndExisting() throws Exception {
        when(blog.setup("default", 5L)).thenReturn(new BlogSetupResponse(List.of("comments"),
                List.of("posts", "categories"), List.of()));
        mvc.perform(post("/api/v1/runtime/apps/5/blog/setup"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created[0]").value("comments"))
                .andExpect(jsonPath("$.existing.length()").value(2));
    }

    @Test
    void rssHasRssContentType() throws Exception {
        when(blog.rss("default", "news")).thenReturn("<?xml version=\"1.0\"?><rss version=\"2.0\"/>");
        mvc.perform(get("/api/v1/public/sites/news/blog/rss.xml"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", startsWith("application/rss+xml")))
                .andExpect(content().string(startsWith("<?xml")));
    }

    @Test
    void commentIs201AndPassesToken() throws Exception {
        when(blog.addComment(eq("default"), eq("news"), eq("hello"), any(), eq("Bearer m")))
                .thenReturn(new PublicItemResponse(9L, Map.of("approved", false), null, null));
        mvc.perform(post("/api/v1/public/sites/news/blog/posts/hello/comments")
                        .header("Authorization", "Bearer m")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Nice\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.approved").value(false));
    }

    @Test
    void commentWithoutTokenIs401() throws Exception {
        when(blog.addComment(any(), any(), any(), any(), isNull()))
                .thenThrow(PublicAccessException.unauthorized("Member token required"));
        mvc.perform(post("/api/v1/public/sites/news/blog/posts/hello/comments")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Nice\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void commentTooLongOrBlankIs400() throws Exception {
        String longBody = "x".repeat(2001);
        mvc.perform(post("/api/v1/public/sites/news/blog/posts/hello/comments")
                        .header("Authorization", "Bearer m")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"" + longBody + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/public/sites/news/blog/posts/hello/comments")
                        .header("Authorization", "Bearer m")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\" \"}"))
                .andExpect(status().isBadRequest());
        verify(blog, never()).addComment(any(), any(), any(), any(BlogRequests.CommentCreate.class), any());
    }

    @Test
    void moderationEndpoints() throws Exception {
        when(blog.moderate("default", 5L, 11L, true)).thenReturn(new RecordResponse(11L, 5L, "comments",
                Map.of("approved", true), 1, "a", null, "a", null, List.of()));
        mvc.perform(patch("/api/v1/runtime/apps/5/blog/comments/11")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approved").value(true));
        mvc.perform(patch("/api/v1/runtime/apps/5/blog/comments/11")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/runtime/apps/5/blog/comments").param("approved", "false"))
                .andExpect(status().isOk());
        verify(blog).comments("default", 5L, false, null, 0, 20);
        mvc.perform(delete("/api/v1/runtime/apps/5/blog/comments/11"))
                .andExpect(status().isNoContent());
        verify(blog).deleteComment("default", 5L, 11L);
    }
}
