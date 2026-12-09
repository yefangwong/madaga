package io.github.yefangwong.csp.portal.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "madaga.home=${user.dir}/../..")
@AutoConfigureMockMvc
class SwaggerDisabledOutsideDevTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void openApiConfigBeanIsNotLoadedOutsideDevProfile() {
        assertTrue(applicationContext.getBeansOfType(OpenApiConfig.class).isEmpty());
    }

    @Test
    @WithMockUser(username = "admin@madaga.com", authorities = {"ROLE_ADMIN", "system:management"})
    void adminCannotAccessApiDocsOutsideDevProfile() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin@madaga.com", authorities = {"ROLE_ADMIN", "system:management"})
    void adminCannotAccessSwaggerUiOutsideDevProfile() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isNotFound());
    }
}

