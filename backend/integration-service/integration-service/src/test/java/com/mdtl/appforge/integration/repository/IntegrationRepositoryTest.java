package com.mdtl.appforge.integration.repository;

import com.mdtl.appforge.integration.constants.EmailStatus;
import com.mdtl.appforge.integration.entity.*;
import com.mdtl.appforge.integration.security.Signatures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class IntegrationRepositoryTest {

    @Autowired
    private WebhookRepository webhooks;
    @Autowired
    private WebhookDeliveryRepository deliveries;
    @Autowired
    private IncomingHookRepository hooks;
    @Autowired
    private IncomingEventRepository events;
    @Autowired
    private EmailLogRepository emailLogs;

    @Test
    void enabledWebhooksAreScopedByTenantAndApplication() {
        webhooks.save(webhook("t1", 1L, true));
        webhooks.save(webhook("t1", 1L, false));
        webhooks.save(webhook("t1", 2L, true));
        WebhookEntity other = webhooks.save(webhook("t2", 1L, true));

        assertThat(webhooks.findByTenantIdAndApplicationIdAndEnabledTrue("t1", 1L)).hasSize(1);
        assertThat(webhooks.findByIdAndTenantId(other.getId(), "t1")).isEmpty();

        WebhookDeliveryEntity d = new WebhookDeliveryEntity();
        d.setTenantId("t2");
        d.setWebhookId(other.getId());
        d.setDeliveryId("abc");
        d.setEvent("e");
        d.setAttempt(1);
        d.setStatusCode(500);
        d.setDurationMs(12);
        deliveries.save(d);
        assertThat(deliveries.findByTenantIdAndWebhookId("t2", other.getId(), PageRequest.of(0, 10))
                .getTotalElements()).isEqualTo(1);
    }

    @Test
    void incomingHookFoundByTokenHashAndStoresLargePayload() {
        IncomingHookEntity h = new IncomingHookEntity();
        h.setTenantId("t1");
        h.setApplicationId(3L);
        h.setName("orders");
        h.setTokenHash(Signatures.sha256Hex("tok"));
        h = hooks.save(h);
        assertThat(hooks.findByTokenHash(Signatures.sha256Hex("tok"))).isPresent();

        IncomingEventEntity ev = new IncomingEventEntity();
        ev.setTenantId("t1");
        ev.setHookId(h.getId());
        ev.setApplicationId(3L);
        ev.setPayload("x".repeat(10_000));
        events.save(ev);
        assertThat(events.findByTenantIdAndHookId("t1", h.getId(), PageRequest.of(0, 5)).getContent())
                .singleElement().satisfies(e -> assertThat(e.getPayload()).hasSize(10_000));

        EmailLogEntity log = new EmailLogEntity();
        log.setTenantId("t1");
        log.setRecipients("a@b.co");
        log.setSubject("s");
        log.setStatus(EmailStatus.FAILED);
        emailLogs.save(log);
        assertThat(emailLogs.findByTenantId("t1", PageRequest.of(0, 5)).getTotalElements()).isEqualTo(1);
    }

    private static WebhookEntity webhook(String tenant, Long app, boolean enabled) {
        WebhookEntity w = new WebhookEntity();
        w.setTenantId(tenant);
        w.setApplicationId(app);
        w.setName("w");
        w.setTargetUrl("https://example.com/hook");
        w.setEvents("*");
        w.setEnabled(enabled);
        return w;
    }
}
