package com.mdtl.appforge.integration.service;

import com.mdtl.appforge.integration.client.OutboundHttpClient;
import com.mdtl.appforge.integration.constants.AuthType;
import com.mdtl.appforge.integration.constants.EmailStatus;
import com.mdtl.appforge.integration.dto.request.ConnectorCallRequest;
import com.mdtl.appforge.integration.dto.request.SendEmailRequest;
import com.mdtl.appforge.integration.dto.response.ConnectorCallResponse;
import com.mdtl.appforge.integration.dto.response.EmailLogResponse;
import com.mdtl.appforge.integration.entity.ConnectorEntity;
import com.mdtl.appforge.integration.exception.BusinessRuleException;
import com.mdtl.appforge.integration.mapper.IntegrationMapper;
import com.mdtl.appforge.integration.mapper.JsonCodec;
import com.mdtl.appforge.integration.repository.ConnectorRepository;
import com.mdtl.appforge.integration.repository.EmailLogRepository;
import com.mdtl.appforge.integration.repository.EmailTemplateRepository;
import com.mdtl.appforge.integration.security.CryptoService;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.service.impl.ConnectorServiceImpl;
import com.mdtl.appforge.integration.service.impl.EmailServiceImpl;
import com.mdtl.appforge.integration.validation.UrlGuard;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.net.InetAddress;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EmailAndConnectorServiceTest {

    private final JsonCodec json = new JsonCodec();

    @Test
    @SuppressWarnings("unchecked")
    void emailWithoutSmtpIsLoggedAsFailedNotThrown() {
        EmailLogRepository logs = mock(EmailLogRepository.class);
        when(logs.save(any())).thenAnswer(inv -> inv.getArgument(0));
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        EmailServiceImpl service = new EmailServiceImpl(mock(EmailTemplateRepository.class), logs,
                new IntegrationMapper(json), new TemplateRenderer(), mock(CurrentUser.class), provider, "", "a@b.c");

        EmailLogResponse r = service.send("t1", new SendEmailRequest(null, "Hi {{n}}", "<p>{{n}}</p>",
                List.of("x@example.com"), Map.of("n", "Ann")));

        assertThat(r.status()).isEqualTo(EmailStatus.FAILED);
        assertThat(r.error()).contains("APPFORGE_SMTP_HOST");
        assertThat(r.subject()).isEqualTo("Hi Ann");
        verifyNoInteractions(provider);
    }

    @Test
    void emailNeedsTemplateOrSubjectAndBody() {
        EmailServiceImpl service = new EmailServiceImpl(mock(EmailTemplateRepository.class),
                mock(EmailLogRepository.class), new IntegrationMapper(json), new TemplateRenderer(),
                mock(CurrentUser.class), null, "", "a@b.c");
        assertThatThrownBy(() -> service.send("t1", new SendEmailRequest(null, "s", null,
                List.of("x@example.com"), null))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void connectorCallAddsDecryptedBearerAndStaysOnHost() throws Exception {
        ConnectorRepository repo = mock(ConnectorRepository.class);
        OutboundHttpClient http = mock(OutboundHttpClient.class);
        CryptoService crypto = new CryptoService(CryptoService.randomKey());
        InetAddress pub = InetAddress.getByName("8.8.8.8");
        ConnectorServiceImpl service = new ConnectorServiceImpl(repo, new IntegrationMapper(json), json, crypto,
                new UrlGuard(false, h -> new InetAddress[]{pub}), http, mock(CurrentUser.class));
        ConnectorEntity c = new ConnectorEntity();
        c.setId(1L);
        c.setTenantId("t1");
        c.setBaseUrl("https://api.example.com/v2");
        c.setAuthType(AuthType.BEARER);
        c.setSecretEnc(crypto.encrypt("tok"));
        when(repo.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(c));
        when(http.exchange(any(), any(), anyMap(), any()))
                .thenReturn(new OutboundHttpClient.HttpResult(201, "{}", "application/json"));

        ConnectorCallResponse r = service.call("t1", 1L,
                new ConnectorCallRequest("POST", "/orders", Map.of("q", "a b"), Map.of("x", 1)));

        assertThat(r.status()).isEqualTo(201);
        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<Map<String, String>> headers = ArgumentCaptor.forClass(Map.class);
        verify(http).exchange(eq("POST"), uri.capture(), headers.capture(), eq("{\"x\":1}"));
        assertThat(uri.getValue().toString()).isEqualTo("https://api.example.com/v2/orders?q=a%20b");
        assertThat(headers.getValue()).containsEntry("Authorization", "Bearer tok");

        for (String bad : new String[]{"/../admin", "@evil.com/", "//evil.com/x", "/x?y=1"}) {
            assertThatThrownBy(() -> service.call("t1", 1L, new ConnectorCallRequest("GET", bad, null, null)))
                    .as(bad).isInstanceOf(BusinessRuleException.class);
        }
    }
}
