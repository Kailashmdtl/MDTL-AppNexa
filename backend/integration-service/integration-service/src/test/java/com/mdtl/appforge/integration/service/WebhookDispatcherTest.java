package com.mdtl.appforge.integration.service;

import com.mdtl.appforge.integration.client.OutboundHttpClient;
import com.mdtl.appforge.integration.dto.request.PublishEventRequest;
import com.mdtl.appforge.integration.dto.response.EventDispatchResponse;
import com.mdtl.appforge.integration.entity.WebhookDeliveryEntity;
import com.mdtl.appforge.integration.entity.WebhookEntity;
import com.mdtl.appforge.integration.mapper.IntegrationMapper;
import com.mdtl.appforge.integration.mapper.JsonCodec;
import com.mdtl.appforge.integration.repository.WebhookDeliveryRepository;
import com.mdtl.appforge.integration.repository.WebhookRepository;
import com.mdtl.appforge.integration.security.CryptoService;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.security.Signatures;
import com.mdtl.appforge.integration.service.impl.WebhookDispatcher;
import com.mdtl.appforge.integration.service.impl.WebhookServiceImpl;
import com.mdtl.appforge.integration.validation.UrlGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WebhookDispatcherTest {

    private WebhookRepository webhooks;
    private WebhookDeliveryRepository deliveries;
    private OutboundHttpClient http;
    private CryptoService crypto;
    private final List<WebhookDeliveryEntity> saved = new ArrayList<>();
    private final List<Long> sleeps = new ArrayList<>();
    private WebhookDispatcher dispatcher;
    private final JsonCodec json = new JsonCodec();

    @BeforeEach
    void setUp() throws Exception {
        webhooks = mock(WebhookRepository.class);
        deliveries = mock(WebhookDeliveryRepository.class);
        http = mock(OutboundHttpClient.class);
        crypto = new CryptoService(CryptoService.randomKey());
        when(deliveries.save(any())).thenAnswer(inv -> {
            saved.add(inv.getArgument(0));
            return inv.getArgument(0);
        });
        InetAddress pub = InetAddress.getByName("8.8.8.8");
        UrlGuard guard = new UrlGuard(false, h -> h.matches("[0-9.]+")
                ? new InetAddress[]{InetAddress.getByName(h)} : new InetAddress[]{pub});
        dispatcher = new WebhookDispatcher(webhooks, deliveries, http, guard, crypto, json, 3, 100, sleeps::add);
    }

    private WebhookEntity hook(String url) {
        WebhookEntity w = new WebhookEntity();
        w.setId(1L);
        w.setTenantId("t1");
        w.setApplicationId(5L);
        w.setTargetUrl(url);
        w.setEvents("record.created");
        w.setHeadersJson("{\"X-Custom\":\"abc\"}");
        w.setSecretEnc(crypto.encrypt("topsecret"));
        when(webhooks.findById(1L)).thenReturn(Optional.of(w));
        return w;
    }

    @Test
    @SuppressWarnings("unchecked")
    void successSignsBodyAndRecordsOneAttempt() {
        hook("https://hooks.example.com/in");
        when(http.exchange(eq("POST"), any(), anyMap(), anyString()))
                .thenReturn(new OutboundHttpClient.HttpResult(200, "ok", "text/plain"));

        assertThat(dispatcher.deliver(1L, "d-1", "record.created", "{\"x\":1}")).isTrue();

        ArgumentCaptor<Map<String, String>> headers = ArgumentCaptor.forClass(Map.class);
        verify(http).exchange(eq("POST"), any(), headers.capture(), eq("{\"x\":1}"));
        assertThat(headers.getValue())
                .containsEntry("X-AppForge-Signature", Signatures.sign("topsecret", "{\"x\":1}"))
                .containsEntry("X-AppForge-Event", "record.created")
                .containsEntry("X-Custom", "abc");
        assertThat(saved).singleElement().satisfies(d -> {
            assertThat(d.isSuccess()).isTrue();
            assertThat(d.getStatusCode()).isEqualTo(200);
            assertThat(d.getAttempt()).isEqualTo(1);
        });
        assertThat(sleeps).isEmpty();
    }

    @Test
    void serverErrorsAndTimeoutsAreRetriedThreeTimesWithBackoff() {
        hook("https://hooks.example.com/in");
        when(http.exchange(any(), any(), anyMap(), anyString()))
                .thenReturn(new OutboundHttpClient.HttpResult(503, "", null))
                .thenThrow(new RuntimeException(new SocketTimeoutException("timeout")))
                .thenReturn(new OutboundHttpClient.HttpResult(500, "", null));

        assertThat(dispatcher.deliver(1L, "d-2", "record.created", "{}")).isFalse();

        assertThat(saved).extracting(WebhookDeliveryEntity::getAttempt).containsExactly(1, 2, 3);
        assertThat(saved).extracting(WebhookDeliveryEntity::getStatusCode).containsExactly(503, null, 500);
        assertThat(saved.get(1).getError()).contains("RuntimeException");
        assertThat(sleeps).containsExactly(100L, 200L);
    }

    @Test
    void clientErrorIsNotRetriedAndBlockedTargetNeverCalled() {
        hook("https://hooks.example.com/in");
        when(http.exchange(any(), any(), anyMap(), anyString()))
                .thenReturn(new OutboundHttpClient.HttpResult(404, "", null));
        assertThat(dispatcher.deliver(1L, "d-3", "e", "{}")).isFalse();
        assertThat(saved).hasSize(1);

        saved.clear();
        reset(http);
        hook("http://127.0.0.1/admin");
        assertThat(dispatcher.deliver(1L, "d-4", "e", "{}")).isFalse();
        verifyNoInteractions(http);
        assertThat(saved).singleElement().satisfies(d -> assertThat(d.getError()).startsWith("Blocked"));
    }

    @Test
    void publishFansOutOnlyToSubscribedWebhooks() {
        WebhookDispatcher asyncDispatcher = mock(WebhookDispatcher.class);
        CurrentUser user = mock(CurrentUser.class);
        WebhookServiceImpl service = new WebhookServiceImpl(webhooks, deliveries, new IntegrationMapper(json), json,
                crypto, mock(UrlGuard.class), asyncDispatcher, user);
        WebhookEntity a = new WebhookEntity();
        a.setId(1L);
        a.setEvents("record.created,record.deleted");
        WebhookEntity b = new WebhookEntity();
        b.setId(2L);
        b.setEvents("*");
        WebhookEntity c = new WebhookEntity();
        c.setId(3L);
        c.setEvents("record.updated");
        when(webhooks.findByTenantIdAndApplicationIdAndEnabledTrue("t1", 5L)).thenReturn(List.of(a, b, c));

        EventDispatchResponse r = service.publish("t1",
                new PublishEventRequest(5L, "record.created", Map.of("id", 9)));

        assertThat(r.webhooksMatched()).isEqualTo(2);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(asyncDispatcher).dispatchAsync(eq(1L), anyString(), eq("record.created"), body.capture());
        verify(asyncDispatcher).dispatchAsync(eq(2L), anyString(), eq("record.created"), anyString());
        verify(asyncDispatcher, never()).dispatchAsync(eq(3L), any(), any(), any());
        assertThat(body.getValue()).contains("\"event\":\"record.created\"").contains("\"payload\":{\"id\":9}");
    }
}
