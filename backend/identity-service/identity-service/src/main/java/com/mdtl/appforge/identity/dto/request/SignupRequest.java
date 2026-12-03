package com.mdtl.appforge.identity.dto.request;

import com.mdtl.appforge.identity.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The email becomes the username. BCrypt reads at most 72 bytes, so longer passwords are refused. */
public record SignupRequest(
        @NotBlank @Size(min = 2, max = 60) String organization,
        @NotBlank @Size(max = 150) String displayName,
        @NotBlank @Email @Size(max = 100) String email,
        @ValidPassword @Size(max = 72) String password) {
}
