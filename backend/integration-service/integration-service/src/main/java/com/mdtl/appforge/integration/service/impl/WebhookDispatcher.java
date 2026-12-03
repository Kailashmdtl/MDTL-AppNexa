package com.mdtl.appforge.integration.service.impl;

import com.mdtl.appforge.integration.client.OutboundHttpClient;
import com.mdtl.appforge.integration.config.AsyncConfig;
import com.mdtl.appforge.integration.constants.ApiPaths;
import com.mdtl.appforge.integration.entity.WebhookDeliveryEntity;
import com.mdtl.appforge.integration.entity.WebhookEntity;
import com.mdtl.appforge.integration.exception.BusinessRuleException;
import com.mdtl.appforge.integration.mapper.JsonCodec;
import com.mdtl.appforge.integration.repository.WebhookDeliveryRepository;
import com.mdtl.appforge.integration.repository.WebhookRepository;
import com.mdtl.appforge.integration.security.CryptoService;
import com.mdtl.appforge.integration.security.Signatures;
import com.mdtl.appforge.integration.validation.UrlGuard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sends one event to one webhook: signs the body (X-AppForge-Signature), POSTs it, records every attempt and
 * retries network errors, 5xx, 408 and 429 up to max-attempts with exponential backoff (backoff-ms * 2^(n-1)).
 * {@link #dispatchAsync} runs on the webhook executor; {@link #deliver} is the synchronous, testable core.
 */
@Component
public class WebhookDispatcher {

    /** Pause between attempts; replaced in tests. */
    public interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    private static final Logger log = LoggerFactory.getLogger(WebhookDispatcher.class);

    private final WebhookRepository webhooks;
    private final WebhookDeliveryRepository deliveries;
    private final OutboundHttpClient http;
    private final UrlGuard urlGuard;
    private final CryptoService crypto;
    private final JsonCodec json;
    private final int maxAttempts;
    private final long backoffMs;
    private final Sleeper sleeper;

    @Autowired
    public WebhookDispatcher(WebhookRepository webhooks, WebhookDeliveryRepository deliveries, OutboundHttpClient http,
                             UrlGuard urlGuard, CryptoService crypto, JsonCodec json,
                             @Value("${appforge.integration.webhook.max-attempts:3}") int maxAttempts,
                             @Value("${appforge.integration.webhook.backoff-ms:1000}") long backoffMs) {
        this(webhooks, deliveries, http, urlGuard, crypto, json, maxAttempts, backoffMs, Thread::sleep);
    }

    public WebhookDispatcher(WebhookRepository webhooks, WebhookDeliveryRepository deliveries, OutboundHttpClient http,
                             UrlGuard urlGuard, CryptoService crypto, JsonCodec json, int maxAttempts, long backoffMs,
                             Sleeper sleeper) {
        this.webhooks = webhooks;
        this.deliveries = deliveries;
        this.http = http;
        this.urlGuard = urlGuard;
        this.crypto = crypto;
        this.json = json;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.backoffMs = Math.max(0, backoffMs);
        this.sleeper = sleeper;
    }

    @Async(AsyncConfig.WEBHOOK_EXECUTOR)
    public void dispatchAsync(Long webhookId, String deliveryId, String event, String body) {
        try {
            deliver(webhookId, deliveryId, event, body);
        } catch (RuntimeException e) {
            log.error("Webhook {} delivery {} failed unexpectedly", webhookId, deliveryId, e);
        }
    }

    /** @return true when the target answered 2xx within max-attempts. */
    public boolean deliver(Long webhookId, String deliveryId, String event, String body) {
        WebhookEntity w = webhooks.findById(webhookId).orElse(null);
        if (w == null || !w.isEnabled()) {
            return false;
        }
        Map<String, String> headers = new LinkedHashMap<>(json.readStringMap(w.getHeadersJson()));
        headers.put("Content-Type", "application/json");
        headers.put("User-Agent", "MDTL-AppForge-Webhook/1.0");
        headers.put(ApiPaths.EVENT_HEADER, event);
        headers.put(ApiPaths.DELIVERY_HEADER, deliveryId);
        if (w.getSecretEnc() != null) {
            headers.put(ApiPaths.SIGNATURE_HEADER, Signatures.sign(crypto.decrypt(w.getSecretEnc()), body));
        }

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            long start = System.nanoTime();
            Integer status = null;
            String error = null;
            boolean retryable = true;
            try {
                URI uri = urlGuard.check(w.getTargetUrl());
                OutboundHttpClient.HttpResult result = http.exchange("POST", uri, headers, body);
                status = result.status();
                if (status >= 200 && status < 300) {
                    record(w, deliveryId, event, attempt, status, true, start, null);
                    return true;
                }
                error = "HTTP " + status;
                retryable = status >= 500 || status == 408 || status == 429;
            } catch (BusinessRuleException e) {
                error = "Blocked: " + e.getMessage();
                retryable = false;
            } catch (RuntimeException e) {
                error = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
            }
            record(w, deliveryId, event, attempt, status, false, start, error);
            if (!retryable || attempt == maxAttempts) {
                break;
            }
            try {
                sleeper.sleep(backoffMs * (1L << (attempt - 1)));
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        log.warn("Webhook {} delivery {} for event {} failed", webhookId, deliveryId, event);
        return false;
    }

    private void record(WebhookEntity w, String deliveryId, String event, int attempt, Integer status,
                        boolean success, long startNanos, String error) {
        WebhookDeliveryEntity d = new WebhookDeliveryEntity();
        d.setTenantId(w.getTenantId());
        d.setWebhookId(w.getId());
        d.setDeliveryId(deliveryId);
        d.setEvent(event);
        d.setAttempt(attempt);
        d.setStatusCode(status);
        d.setSuccess(success);
        d.setDurationMs((System.nanoTime() - startNanos) / 1_000_000);
        d.setError(error == null || error.length() <= 1000 ? error : error.substring(0, 1000));
        deliveries.save(d);
    }
}
