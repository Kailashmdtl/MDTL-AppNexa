package com.mdtl.appforge.datasource.validation;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.dto.request.DatasourceRequest;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.regex.Pattern;

/** Type-specific checks, so host / database values cannot inject extra JDBC URL properties. */
public final class ConnectionSettingsValidator {

    private static final Pattern HOST = Pattern.compile("^[A-Za-z0-9._\\-\\\\]+$");
    private static final Pattern DATABASE = Pattern.compile("^[A-Za-z0-9 _.\\-$]+$");
    private static final Pattern H2_DATABASE = Pattern.compile("^mem:[A-Za-z0-9_]+(;DB_CLOSE_DELAY=-1)?(;MODE=[A-Za-z]+)?$");

    private ConnectionSettingsValidator() {
    }

    public static void validate(DatasourceRequest r, boolean allowH2) {
        DatasourceType type = r.type();
        switch (type) {
            case REST_API -> {
                if (!StringUtils.hasText(r.baseUrl())) {
                    throw new BusinessRuleException("baseUrl is required for a REST_API datasource");
                }
                try {
                    URI uri = URI.create(r.baseUrl().trim());
                    if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme())) {
                        throw new BusinessRuleException("baseUrl must start with http:// or https://");
                    }
                } catch (IllegalArgumentException e) {
                    throw new BusinessRuleException("baseUrl is not a valid URL");
                }
            }
            case H2 -> {
                if (!allowH2) {
                    throw new BusinessRuleException("Datasource type H2 is internal and not enabled");
                }
                if (r.databaseName() == null || !H2_DATABASE.matcher(r.databaseName().trim()).matches()) {
                    throw new BusinessRuleException("H2 databaseName must look like mem:name");
                }
            }
            default -> {
                if (!StringUtils.hasText(r.host()) || !HOST.matcher(r.host().trim()).matches()) {
                    throw new BusinessRuleException("host is required and may contain only letters, digits, '.', '-', '_' or '\\'");
                }
                if (StringUtils.hasText(r.databaseName()) && !DATABASE.matcher(r.databaseName().trim()).matches()) {
                    throw new BusinessRuleException("databaseName contains invalid characters");
                }
            }
        }
    }
}
