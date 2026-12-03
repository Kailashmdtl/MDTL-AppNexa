package com.mdtl.appforge.identity.service;

import com.mdtl.appforge.identity.dto.request.SignupRequest;
import com.mdtl.appforge.identity.dto.response.LoginResponse;
import com.mdtl.appforge.identity.exception.DuplicateResourceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "appforge.security.dev-random-secret=true")
@Transactional
class SignupServiceTest {

    @Autowired
    private SignupService service;

    @Test
    void createsOrganizationWithAdminAndLogsIn() {
        LoginResponse r = service.signup(request("Acme Motors Ltd.", "Jane@Acme.test"));

        assertThat(r.accessToken()).isNotBlank();
        assertThat(r.user().tenantId()).isEqualTo("acme-motors-ltd");
        assertThat(r.user().username()).isEqualTo("jane@acme.test");
        assertThat(r.user().roles()).containsExactly("ADMIN");
    }

    @Test
    void cannotJoinAnExistingOrganization() {
        service.signup(request("Acme", "jane@acme.test"));

        assertThatThrownBy(() -> service.signup(request("ACME!", "mallory@evil.test")))
                .isInstanceOf(DuplicateResourceException.class);
        assertThatThrownBy(() -> service.signup(request("Default", "mallory@evil.test")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    private static SignupRequest request(String organization, String email) {
        return new SignupRequest(organization, "Jane", email, "abcdefg1");
    }
}
