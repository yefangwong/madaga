package io.github.yefangwong.csp.portal.config;

import com.dehongfang.csp.base.util.EncryptUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "madaga.home=${user.dir}/../..",
        "spring.autoconfigure.exclude=com.baomidou.dynamic.datasource.spring.boot.autoconfigure.DynamicDataSourceAutoConfiguration"
})
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class SwaggerSecurityTest {

    private static final String ENCRYPTED_ADMIN_CREDENTIAL = "AMxuUEWwcGIjl_x7otWnbw";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedUserIsRedirectedToLoginForSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/signUp"));
    }

    @Test
    void unauthenticatedUserIsRedirectedToLoginForApiDocs() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/signUp"));
    }

    @Test
    @WithMockUser(username = "test@madaga.com", authorities = {"ROLE_TEST", "sys:user:info"})
    void nonAdminUserReceives403ForApiDocs() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/json"));
    }

    @Test
    @WithMockUser(username = "test@madaga.com", authorities = {"ROLE_TEST", "sys:user:info"})
    void nonAdminUserReceives403ForSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@madaga.com", authorities = {"ROLE_ADMIN", "system:management"})
    void adminUserCanAccessApiDocsInDevProfile() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"));
    }

    @Test
    @WithMockUser(username = "admin@madaga.com", authorities = {"ROLE_ADMIN", "system:management"})
    void adminUserCanAccessSwaggerUiInDevProfile() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void loggedOutAdminCannotAccessSwaggerUiOrApiDocs() throws Exception {
        String adminCredential = String.valueOf(EncryptUtil.decrypt(ENCRYPTED_ADMIN_CREDENTIAL));
        MvcResult loginResult = mockMvc.perform(post("/auth/signIn")
                        .with(csrf())
                        .param("username", "admin@madaga.com")
                        .param("password", adminCredential))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard/index"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/swagger-ui/index.html").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(post("/auth/signOut")
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?logout"));

        mockMvc.perform(get("/swagger-ui/index.html").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/signUp"));

        mockMvc.perform(get("/v3/api-docs").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/signUp"));
    }
}

