package com.mdtl.appforge.identity.config;

import com.mdtl.appforge.identity.constants.ApiPaths;
import com.mdtl.appforge.identity.dto.request.CreateUserRequest;
import com.mdtl.appforge.identity.repository.UserRepository;
import com.mdtl.appforge.identity.service.UserService;
import com.mdtl.appforge.identity.validation.PasswordValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Creates user "admin" (role ADMIN) in tenant "default" when the tenant has no users and APPFORGE_ADMIN_PASSWORD is set. */
@Component
public class AdminBootstrap implements ApplicationRunner {

    public static final String ADMIN_USERNAME = "admin";
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository repository;
    private final UserService userService;
    private final String adminPassword;

    public AdminBootstrap(UserRepository repository, UserService userService,
                          @Value("${appforge.bootstrap.admin-password:}") String adminPassword) {
        this.repository = repository;
        this.userService = userService;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.countByTenantId(ApiPaths.DEFAULT_TENANT) > 0) {
            return;
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("No users exist in tenant '{}'. To create the first admin, set env APPFORGE_ADMIN_PASSWORD "
                    + "(min 8 chars, a letter and a digit) and restart; user '{}' will be created.",
                    ApiPaths.DEFAULT_TENANT, ADMIN_USERNAME);
            return;
        }
        if (!PasswordValidator.isStrong(adminPassword)) {
            log.error("APPFORGE_ADMIN_PASSWORD does not meet the password rules (min 8 chars, a letter and a digit); "
                    + "admin user not created");
            return;
        }
        userService.create(ApiPaths.DEFAULT_TENANT, new CreateUserRequest(ADMIN_USERNAME, null, "Administrator",
                adminPassword, Set.of("ADMIN")));
        log.info("Bootstrap: created user '{}' with role ADMIN in tenant '{}'", ADMIN_USERNAME, ApiPaths.DEFAULT_TENANT);
    }
}
