package io.github.yefangwong.csp.portal.config;

import com.dehongfang.csp.base.util.EncryptUtil;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "madaga.home=${user.dir}/../..",
        "spring.autoconfigure.exclude=com.baomidou.dynamic.datasource.spring.boot.autoconfigure.DynamicDataSourceAutoConfiguration"
})
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class RememberMeSecurityTest {

    private static final String ENCRYPTED_ADMIN_CREDENTIAL = "AMxuUEWwcGIjl_x7otWnbw";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void loginWithoutRememberMeDoesNotIssueRememberMeCookie() throws Exception {
        String adminCredential = String.valueOf(EncryptUtil.decrypt(ENCRYPTED_ADMIN_CREDENTIAL));

        MvcResult result = mockMvc.perform(post("/auth/signIn")
                        .with(csrf())
                        .param("username", "admin@madaga.com")
                        .param("password", adminCredential))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard/index"))
                .andReturn();

        Cookie rememberMeCookie = result.getResponse().getCookie(SecurityConfig.REMEMBER_ME_COOKIE_NAME);
        assertNull(rememberMeCookie);
    }

    @Test
    void rememberMeAuthenticatesNewSessionRotatesTokenAndRevokesOnLogout() throws Exception {
        String adminCredential = String.valueOf(EncryptUtil.decrypt(ENCRYPTED_ADMIN_CREDENTIAL));

        // 1. 勾選 remember-me 登入，應核發 HttpOnly 的持久化 Cookie
        MvcResult loginResult = mockMvc.perform(post("/auth/signIn")
                        .with(csrf())
                        .param("username", "admin@madaga.com")
                        .param("password", adminCredential)
                        .param("remember-me", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard/index"))
                .andReturn();

        Cookie initialCookie = loginResult.getResponse().getCookie(SecurityConfig.REMEMBER_ME_COOKIE_NAME);
        assertNotNull(initialCookie);
        assertTrue(initialCookie.isHttpOnly());
        assertEquals(604800, initialCookie.getMaxAge());

        // 2. 不帶原 Session（模擬關閉瀏覽器後重開），僅帶 Remember-Me Cookie 點擊「系統展示 Demo」(/auth/signUp)，應直接導向 /dashboard/index
        MvcResult signUpRedirect = mockMvc.perform(get("/auth/signUp")
                        .cookie(initialCookie))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard/index"))
                .andReturn();

        Cookie rotatedCookie = signUpRedirect.getResponse().getCookie(SecurityConfig.REMEMBER_ME_COOKIE_NAME);
        assertNotNull(rotatedCookie);
        assertNotEquals(initialCookie.getValue(), rotatedCookie.getValue());

        MockHttpSession resumedSession = (MockHttpSession) signUpRedirect.getRequest().getSession(false);
        assertNotNull(resumedSession);

        // 2b. 繼續使用恢復後的 Session 存取受保護 API，應可直接通過
        mockMvc.perform(get("/v3/api-docs").session(resumedSession))
                .andExpect(status().isOk());

        // 3. 登出後應清除 Remember-Me Cookie 並撤銷資料庫中的持久化 Token
        MvcResult logoutResult = mockMvc.perform(post("/auth/signOut")
                        .with(csrf())
                        .session(resumedSession)
                        .cookie(rotatedCookie))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?logout"))
                .andReturn();

        Cookie clearedCookie = logoutResult.getResponse().getCookie(SecurityConfig.REMEMBER_ME_COOKIE_NAME);
        assertNotNull(clearedCookie);
        assertEquals(0, clearedCookie.getMaxAge());

        // 4. 登出後再用原本或輪換後的 Cookie 存取受保護端點，應被導回登入頁
        mockMvc.perform(get("/v3/api-docs").cookie(rotatedCookie))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/signUp"));

        mockMvc.perform(get("/dashboard/index").cookie(initialCookie))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/signUp"));
    }
}

