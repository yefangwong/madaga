package io.github.yefangwong.csp.portal.controller.semantic;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "madaga.home=${user.dir}/../..")
@AutoConfigureMockMvc
class SemanticInferenceRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SemanticInferenceRestController controller;

    @Test
    @WithMockUser(username = "admin@madaga.com", authorities = {"ROLE_ADMIN", "system:management"})
    void inferCompilesSqlWithoutExecutingDbAndWithoutLeakingErd() throws Exception {
        String body = "{\"question\":\"查詢資訊部所有員工的姓名與年齡\",\"allowedTables\":[\"employee\",\"department\"]}";

        mockMvc.perform(post("/api/v1/semantic/infer")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.rowCount", is(0)))
                .andExpect(jsonPath("$.data.cloudPayloadJson", not(containsString("\"employee\""))))
                .andExpect(jsonPath("$.data.cloudPayloadJson", not(containsString("\"department\""))))
                .andExpect(jsonPath("$.data.rehydratedSql", containsString("FROM employee")));
    }

    @Test
    @WithMockUser(username = "admin@madaga.com", authorities = {"ROLE_ADMIN", "system:management"})
    void executeRunsHumanApprovedSqlAfterSecondarySqlGuard() throws Exception {
        String body = "{\"sql\":\"SELECT d.name AS 部門名稱, COUNT(e.id) AS 員工人數 FROM department d LEFT JOIN employee e ON e.dep_id = d.id GROUP BY d.id, d.name ORDER BY 員工人數 DESC;\",\"allowedTables\":[\"employee\",\"department\"],\"humanEdited\":true}";

        mockMvc.perform(post("/api/v1/semantic/execute")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.humanEdited", is(true)))
                .andExpect(jsonPath("$.data.rowCount", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.data.columns[0]", is("部門名稱")))
                .andExpect(jsonPath("$.data.columns[1]", is("員工人數")));
    }

    @Test
    @WithMockUser(username = "admin@madaga.com", authorities = {"ROLE_ADMIN", "system:management"})
    void executeBlocksUnauthorizedTableOrDangerousSqlAfterHumanEdit() throws Exception {
        String unauthorizedBody = "{\"sql\":\"SELECT username FROM sys_user;\",\"allowedTables\":[\"employee\",\"department\"],\"humanEdited\":true}";
        mockMvc.perform(post("/api/v1/semantic/execute")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unauthorizedBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("LLM-SQL-Guard")));

        String destructiveBody = "{\"sql\":\"DELETE FROM employee;\",\"allowedTables\":[\"employee\",\"department\"],\"humanEdited\":true}";
        mockMvc.perform(post("/api/v1/semantic/execute")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(destructiveBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("LLM-SQL-Guard")));
    }

    @Test
    @WithMockUser(username = "test@madaga.com", authorities = {"ROLE_TEST", "sys:user:info"})
    void nonAdminReceives403ForInferAndExecuteApis() throws Exception {
        String inferBody = "{\"question\":\"查詢資訊部所有員工\",\"allowedTables\":[\"employee\",\"department\"]}";
        mockMvc.perform(post("/api/v1/semantic/infer")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inferBody))
                .andExpect(status().isForbidden());

        String execBody = "{\"sql\":\"SELECT name FROM employee\",\"allowedTables\":[\"employee\"],\"humanEdited\":false}";
        mockMvc.perform(post("/api/v1/semantic/execute")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(execBody))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@madaga.com", authorities = {"ROLE_ADMIN"})
    void sqlGuardRejectsUnsafeOrUnauthorizedQueries() {
        assertFalse(controller.passesSqlGuard("DROP TABLE employee", Collections.singleton("employee")));
        assertFalse(controller.passesSqlGuard("DELETE FROM employee", Collections.singleton("employee")));
        assertFalse(controller.passesSqlGuard("SELECT * FROM employee; DROP TABLE employee", Collections.singleton("employee")));
        assertFalse(controller.passesSqlGuard("SELECT * FROM sys_user", Collections.singleton("employee")));
        assertFalse(controller.passesSqlGuard("SELECT * FROM department", Collections.singleton("employee")));
        assertTrue(controller.passesSqlGuard("SELECT name FROM employee;", Collections.singleton("employee")));
    }
}
