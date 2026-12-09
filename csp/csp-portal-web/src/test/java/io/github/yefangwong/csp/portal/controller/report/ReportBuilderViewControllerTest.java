package io.github.yefangwong.csp.portal.controller.report;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportBuilderViewControllerTest {

    private final ReportBuilderViewController controller = new ReportBuilderViewController();

    @Test
    void builderPageReturnsReportBuilderView() {
        assertEquals("report/builder", controller.builderPage());
    }
}

