package io.github.yefangwong.csp.portal.controller.report;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "madaga.home=${user.dir}/../..")
@AutoConfigureMockMvc
class ReportBuilderRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "test@madaga.com", authorities = {"ROLE_TEST"})
    void previewDetailReportFiltersAndSortsRealSqliteData() throws Exception {
        String body = "{"
                + "\"tables\":[\"employee\",\"department\"],"
                + "\"columns\":[\"employee.number\",\"employee.name\",\"employee.age\",\"department.name\"],"
                + "\"filters\":[{\"fieldKey\":\"department.name\",\"operator\":\"EQ\",\"value\":\"資訊部\"}],"
                + "\"sorts\":[{\"fieldKey\":\"employee.age\",\"direction\":\"DESC\"}],"
                + "\"limit\":10"
                + "}";

        mockMvc.perform(post("/api/v1/reports/preview")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.rowCount", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data.columns[0]", is("員工工號")))
                .andExpect(jsonPath("$.data.columns[1]", is("員工姓名")));
    }

    @Test
    @WithMockUser(username = "test@madaga.com", authorities = {"ROLE_TEST"})
    void previewSummaryReportAggregatesDepartmentMetrics() throws Exception {
        String body = "{"
                + "\"tables\":[\"employee\",\"department\"],"
                + "\"groupBy\":[\"department.name\"],"
                + "\"metrics\":["
                + "{\"fieldKey\":\"employee.id\",\"aggregation\":\"COUNT\",\"alias\":\"員工人數\"},"
                + "{\"fieldKey\":\"employee.age\",\"aggregation\":\"AVG\",\"alias\":\"平均年齡\"}"
                + "],"
                + "\"sorts\":[{\"fieldKey\":\"department.name\",\"direction\":\"ASC\"}],"
                + "\"limit\":10"
                + "}";

        mockMvc.perform(post("/api/v1/reports/preview")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.rowCount", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data.columns[0]", is("部門名稱")))
                .andExpect(jsonPath("$.data.columns[1]", is("員工人數")))
                .andExpect(jsonPath("$.data.columns[2]", is("平均年齡")));
    }

    @Test
    @WithMockUser(username = "test@madaga.com", authorities = {"ROLE_TEST"})
    void previewRejectsUnauthorizedTableOrField() throws Exception {
        String badTable = "{\"tables\":[\"sys_user\"],\"columns\":[\"employee.name\"]}";
        mockMvc.perform(post("/api/v1/reports/preview")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badTable))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("未授權")));

        String badField = "{\"tables\":[\"employee\"],\"columns\":[\"sys_user.password\"]}";
        mockMvc.perform(post("/api/v1/reports/preview")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badField))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("白名單")));
    }
}

