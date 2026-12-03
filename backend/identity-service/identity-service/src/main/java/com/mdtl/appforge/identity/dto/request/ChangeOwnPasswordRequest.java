package com.mdtl.appforge.identity.dto.request;

import com.mdtl.appforge.identity.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

/** The logged-in user changes their own password. */
public record ChangeOwnPasswordRequest(@NotBlank String currentPassword, @ValidPassword String newPassword) {
}
