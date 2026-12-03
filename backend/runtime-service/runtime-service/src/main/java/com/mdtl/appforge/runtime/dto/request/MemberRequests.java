package com.mdtl.appforge.runtime.dto.request;

import com.mdtl.appforge.runtime.constants.CmsEnums.MemberStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request bodies of the site-member endpoints. */
public final class MemberRequests {

    private MemberRequests() {
    }

    public record Signup(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @Size(max = 150) String displayName) {
    }

    public record Login(
            @NotBlank @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password) {
    }

    public record StatusChange(@NotNull MemberStatus status) {
    }
}
