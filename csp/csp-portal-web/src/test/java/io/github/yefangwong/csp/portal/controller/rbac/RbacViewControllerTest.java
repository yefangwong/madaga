package io.github.yefangwong.csp.portal.controller.rbac;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RbacViewControllerTest {

    private final RbacViewController controller = new RbacViewController();

    @Test
    void controllerRequiresAdminOrSystemManagementAuthority() {
        PreAuthorize preAuthorize = RbacViewController.class.getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertTrue(preAuthorize.value().contains("ROLE_ADMIN"));
        assertTrue(preAuthorize.value().contains("system:management"));
    }

    @Test
    void usersPageReturnsRbacUsersView() {
        assertEquals("rbac/users", controller.usersPage());
    }

    @Test
    void rolesPageReturnsRbacRolesView() {
        assertEquals("rbac/roles", controller.rolesPage());
    }

    @Test
    void permissionsPageReturnsRbacPermissionsView() {
        assertEquals("rbac/permissions", controller.permissionsPage());
    }
}

