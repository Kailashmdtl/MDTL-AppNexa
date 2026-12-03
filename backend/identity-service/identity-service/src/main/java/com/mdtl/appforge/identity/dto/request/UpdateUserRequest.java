package com.mdtl.appforge.identity.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(@Email @Size(max = 254) String email, @Size(max = 150) String displayName) {
}
