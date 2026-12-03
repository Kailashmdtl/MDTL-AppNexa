package com.mdtl.appforge.identity.dto.request;

import com.mdtl.appforge.identity.validation.ValidPassword;

/** Admin sets a new password for a user. */
public record ResetPasswordRequest(@ValidPassword String newPassword) {
}
