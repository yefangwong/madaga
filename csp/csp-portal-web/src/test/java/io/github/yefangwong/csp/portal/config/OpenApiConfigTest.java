package io.github.yefangwong.csp.portal.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Profile;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiConfigTest {

    @Test
    void openApiConfigIsRestrictedToDevProfile() {
        Profile profile = OpenApiConfig.class.getAnnotation(Profile.class);
        assertNotNull(profile);
        assertArrayEquals(new String[]{"dev"}, profile.value());
    }

    @Test
    void openApiMetadataAndSecuritySchemeAreConfigured() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.cspPortalOpenAPI();

        assertNotNull(openAPI.getInfo());
        assertEquals("Madaga CSP Portal API", openAPI.getInfo().getTitle());
        assertNotNull(openAPI.getComponents());

        SecurityScheme scheme = openAPI.getComponents()
                .getSecuritySchemes()
                .get(OpenApiConfig.SESSION_SECURITY_SCHEME);
        assertNotNull(scheme);
        assertEquals(SecurityScheme.Type.APIKEY, scheme.getType());
        assertEquals(SecurityScheme.In.COOKIE, scheme.getIn());
        assertEquals("JSESSIONID", scheme.getName());
    }

    @Test
    void groupedOpenApiMatchesRestPathsAndExcludesTestEndpoints() {
        OpenApiConfig config = new OpenApiConfig();
        GroupedOpenApi group = config.cspPortalApiGroup();

        assertEquals("csp-portal-api", group.getGroup());
        assertTrue(group.getPathsToMatch().containsAll(Arrays.asList("/api/**", "/sysUser/**", "/contact/**")));
        assertTrue(group.getPathsToExclude().contains("/test/**"));
    }
}

