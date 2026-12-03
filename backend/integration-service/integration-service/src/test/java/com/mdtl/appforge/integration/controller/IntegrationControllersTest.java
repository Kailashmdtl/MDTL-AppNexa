package com.mdtl.appforge.integration.controller;

import com.mdtl.appforge.integration.constants.EmailStatus;
import com.mdtl.appforge.integration.dto.response.EmailLogResponse;
import com.mdtl.appforge.integration.dto.response.EventDispatchResponse;
import com.mdtl.appforge.integration.dto.response.HookReceivedResponse;
import com.mdtl.appforge.integration.dto.response.WebhookResponse;
import com.mdtl.appforge.integration.exception.BusinessRuleException;
import com.mdtl.appforge.integration.exception.GlobalExceptionHandler;
import com.mdtl.appforge.integration.exception.ResourceNotFoundException;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.service.EmailService;
import com.mdtl.appforge.integration.service.IncomingHookService;
import com.mdtl.appforge.integration.service.WebhookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IntegrationControllersTest {

    private WebhookService webhooks;
    private IncomingHookService incoming;
    private EmailService email;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        webhooks = mock(WebhookService.class);
        incoming = mock(IncomingHookService.class);
        email = mock(EmailService.class);
        CurrentUser user = new CurrentUser();
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new WebhookController(webhooks, user),
                        new IncomingHookController(incoming, user), new EmailController(email, user))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createWebhookReturns201() throws Exception {
        when(webhooks.create(eq("t1"), any())).thenReturn(new WebhookResponse(4L, "t1", 5L, "n",
                "https://x.example.com", List.of("a"), Map.of(), true, "gen", true, "u", null, null));
        mvc.perform(post("/api/v1/webhooks").header("X-Tenant-Id", "t1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":5,\"name\":\"n\",\"targetUrl\":\"https://x.example.com\",\"events\":[\"a\"]}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/webhooks/4"))
                .andExpect(jsonPath("$.signingSecret").value("gen"));
    }

    @Test
    void invalidWebhookIs400AndBlockedTargetIs422() throws Exception {
        mvc.perform(post("/api/v1/webhooks").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"n\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.events").exists())
                .andExpect(jsonPath("$.fieldErrors.targetUrl").exists());
        when(webhooks.create(any(), any())).thenThrow(new BusinessRuleException("Target host is not allowed"));
        mvc.perform(post("/api/v1/webhooks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":5,\"name\":\"n\",\"targetUrl\":\"http://localhost\",\"events\":[\"a\"]}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void publishEventIs202() throws Exception {
        when(webhooks.publish(eq("default"), any())).thenReturn(new EventDispatchResponse(5L, "e", 1, List.of("d")));
        mvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":5,\"event\":\"e\",\"payload\":{\"a\":[1,2]}}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.webhooksMatched").value(1));
    }

    @Test
    void incomingHookStoresRawPayloadAndUnknownTokenIs404() throws Exception {
        when(incoming.receive(eq("good"), any(), eq("{\"k\":1}"), any()))
                .thenReturn(new HookReceivedResponse(1L, Instant.now()));
        when(incoming.receive(eq("bad"), any(), any(), any()))
                .thenThrow(new ResourceNotFoundException("Hook", "unknown token"));
        mvc.perform(post("/api/v1/hooks/good").contentType(MediaType.APPLICATION_JSON).content("{\"k\":1}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.eventId").value(1));
        mvc.perform(post("/api/v1/hooks/bad").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void sendEmailValidatesRecipients() throws Exception {
        mvc.perform(post("/api/v1/email/send").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"s\",\"body\":\"b\",\"to\":[\"not-an-email\"]}"))
                .andExpect(status().isBadRequest());
        when(email.send(any(), any())).thenReturn(new EmailLogResponse(1L, null, List.of("a@b.co"), "s",
                EmailStatus.FAILED, "SMTP is not configured", "u", null, null));
        mvc.perform(post("/api/v1/email/send").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"s\",\"body\":\"b\",\"to\":[\"a@b.co\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }
}
