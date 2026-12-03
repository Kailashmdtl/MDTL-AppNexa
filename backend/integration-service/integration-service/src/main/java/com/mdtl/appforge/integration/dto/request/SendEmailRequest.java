package com.mdtl.appforge.integration.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/** Either templateId, or subject + body. Variable values are HTML-escaped into the body. */
public record SendEmailRequest(
        Long templateId,
        @Size(max = 500) String subject,
        @Size(max = 100000) String body,
        @NotEmpty @Size(max = 50) List<@NotBlank @Email @Size(max = 254) String> to,
        Map<String, Object> variables) {
}
