package io.github.yefangwong.csp.portal.controller.semantic;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SemanticWorkbenchViewControllerTest {

    private final SemanticWorkbenchViewController controller = new SemanticWorkbenchViewController();

    @Test
    void controllerRequiresAdminOrSystemManagementAuthority() {
        PreAuthorize preAuthorize = SemanticWorkbenchViewController.class.getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertTrue(preAuthorize.value().contains("ROLE_ADMIN"));
        assertTrue(preAuthorize.value().contains("system:management"));
    }

    @Test
    void workbenchPageReturnsSemanticWorkbenchView() {
        assertEquals("semantic/workbench", controller.workbenchPage());
    }

    @Test
    void ontologyPageReturnsSemanticOntologyView() {
        assertEquals("semantic/ontology", controller.ontologyPage());
    }
}

