package com.mdtl.appforge.identity.dto.request;

import com.mdtl.appforge.identity.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 100)
        @Pattern(regexp = "^[A-Za-z0-9._@-]+$", message = "may contain letters, digits and . _ @ -") String username,
        @Email @Size(max = 254) String email,
        @Size(max = 150) String displayName,
        @ValidPassword String password,
        Set<String> roles) {
}
