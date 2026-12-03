package com.mdtl.appforge.integration.service.impl;

import com.mdtl.appforge.integration.constants.EmailStatus;
import com.mdtl.appforge.integration.dto.request.EmailTemplateRequest;
import com.mdtl.appforge.integration.dto.request.SendEmailRequest;
import com.mdtl.appforge.integration.dto.response.EmailLogResponse;
import com.mdtl.appforge.integration.dto.response.EmailTemplateResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.entity.EmailLogEntity;
import com.mdtl.appforge.integration.entity.EmailTemplateEntity;
import com.mdtl.appforge.integration.exception.BusinessRuleException;
import com.mdtl.appforge.integration.exception.DuplicateResourceException;
import com.mdtl.appforge.integration.exception.ResourceNotFoundException;
import com.mdtl.appforge.integration.mapper.IntegrationMapper;
import com.mdtl.appforge.integration.repository.EmailLogRepository;
import com.mdtl.appforge.integration.repository.EmailTemplateRepository;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.service.EmailService;
import com.mdtl.appforge.integration.service.TemplateRenderer;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

@Service
@Transactional
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final EmailTemplateRepository templates;
    private final EmailLogRepository logs;
    private final IntegrationMapper mapper;
    private final TemplateRenderer renderer;
    private final CurrentUser currentUser;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String smtpHost;
    private final String from;

    public EmailServiceImpl(EmailTemplateRepository templates, EmailLogRepository logs, IntegrationMapper mapper,
                            TemplateRenderer renderer, CurrentUser currentUser,
                            ObjectProvider<JavaMailSender> mailSender,
                            @Value("${spring.mail.host:}") String smtpHost,
                            @Value("${appforge.integration.mail-from:noreply@appforge.local}") String from) {
        this.templates = templates;
        this.logs = logs;
        this.mapper = mapper;
        this.renderer = renderer;
        this.currentUser = currentUser;
        this.mailSender = mailSender;
        this.smtpHost = smtpHost;
        this.from = from;
    }

    @Override
    public EmailTemplateResponse createTemplate(String tenantId, EmailTemplateRequest request) {
        String name = request.name().trim();
        if (templates.existsByTenantIdAndName(tenantId, name)) {
            throw new DuplicateResourceException("An email template named '" + name + "' already exists");
        }
        EmailTemplateEntity e = new EmailTemplateEntity();
        e.setTenantId(tenantId);
        e.setCreatedBy(currentUser.id());
        apply(e, request, name);
        return mapper.toResponse(templates.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public EmailTemplateResponse getTemplate(String tenantId, Long id) {
        return mapper.toResponse(findTemplate(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EmailTemplateResponse> listTemplates(String tenantId, Pageable pageable) {
        return PageResponse.of(templates.findByTenantId(tenantId, pageable), mapper::toResponse);
    }

    @Override
    public EmailTemplateResponse updateTemplate(String tenantId, Long id, EmailTemplateRequest request) {
        EmailTemplateEntity e = findTemplate(tenantId, id);
        String name = request.name().trim();
        if (templates.existsByTenantIdAndNameAndIdNot(tenantId, name, id)) {
            throw new DuplicateResourceException("An email template named '" + name + "' already exists");
        }
        apply(e, request, name);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(templates.save(e));
    }

    @Override
    public void deleteTemplate(String tenantId, Long id) {
        templates.delete(findTemplate(tenantId, id));
    }

    @Override
    public EmailLogResponse send(String tenantId, SendEmailRequest request) {
        String subjectTpl;
        String bodyTpl;
        Long templateId = null;
        if (request.templateId() != null) {
            EmailTemplateEntity t = findTemplate(tenantId, request.templateId());
            subjectTpl = t.getSubject();
            bodyTpl = t.getBody();
            templateId = t.getId();
        } else {
            if (!StringUtils.hasText(request.subject()) || !StringUtils.hasText(request.body())) {
                throw new BusinessRuleException("Provide templateId, or both subject and body");
            }
            subjectTpl = request.subject();
            bodyTpl = request.body();
        }
        Map<String, Object> vars = request.variables() == null ? Map.of() : request.variables();
        String subject = renderer.renderSubject(subjectTpl, vars);
        String body = renderer.renderHtml(bodyTpl, vars);
        String[] to = request.to().stream().map(String::trim).distinct().toArray(String[]::new);

        EmailLogEntity entry = new EmailLogEntity();
        entry.setTenantId(tenantId);
        entry.setTemplateId(templateId);
        entry.setRecipients(String.join(",", to));
        entry.setSubject(subject.length() <= 500 ? subject : subject.substring(0, 500));
        entry.setCreatedBy(currentUser.id());

        JavaMailSender sender = StringUtils.hasText(smtpHost) ? mailSender.getIfAvailable() : null;
        if (sender == null) {
            log.warn("SMTP is not configured (APPFORGE_SMTP_HOST); email to {} recipient(s) not sent", to.length);
            fail(entry, "SMTP is not configured (set APPFORGE_SMTP_HOST)");
            return mapper.toResponse(logs.save(entry));
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);
            sender.send(message);
            entry.setStatus(EmailStatus.SENT);
            entry.setSentAt(Instant.now());
        } catch (Exception ex) {
            log.warn("Sending email failed: {}", ex.getMessage());
            fail(entry, ex.getClass().getSimpleName() + (ex.getMessage() == null ? "" : ": " + ex.getMessage()));
        }
        return mapper.toResponse(logs.save(entry));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EmailLogResponse> logs(String tenantId, Pageable pageable) {
        return PageResponse.of(logs.findByTenantId(tenantId, pageable), mapper::toResponse);
    }

    private static void fail(EmailLogEntity entry, String reason) {
        entry.setStatus(EmailStatus.FAILED);
        entry.setError(reason.length() <= 1000 ? reason : reason.substring(0, 1000));
    }

    private static void apply(EmailTemplateEntity e, EmailTemplateRequest r, String name) {
        e.setApplicationId(r.applicationId());
        e.setName(name);
        e.setSubject(r.subject());
        e.setBody(r.body());
    }

    private EmailTemplateEntity findTemplate(String tenantId, Long id) {
        return templates.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Email template", id));
    }
}
