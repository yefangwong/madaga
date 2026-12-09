package io.github.yefangwong.csp.portal.controller.auth;

import com.dehongfang.csp.base.util.EncryptUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.RememberMeAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AuthControllerTest {

    private static final String ENCRYPTED_TEST_CREDENTIAL = "AMxuUEWwcGIjl_x7otWnbw";

    private AuthController authController;

    @BeforeEach
    public void setUp() {
        authController = new AuthController();
    }

    @Test
    public void testSignUpPageWhenUnauthenticated() {
        assertEquals("auth/signUp", authController.signUpPage(null));
    }

    @Test
    public void testSignUpPageWhenAnonymous() {
        AnonymousAuthenticationToken anonymous = new AnonymousAuthenticationToken(
                "anonKey", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));
        assertEquals("auth/signUp", authController.signUpPage(anonymous));
    }

    @Test
    public void testSignUpPageRedirectsWhenRememberMeAuthenticated() {
        RememberMeAuthenticationToken rememberMeAuth = new RememberMeAuthenticationToken(
                "rememberKey", "admin@madaga.com", AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
        assertEquals("redirect:/dashboard/index", authController.signUpPage(rememberMeAuth));
    }

    @Test
    public void testBCrypt() {
        String credential = String.valueOf(EncryptUtil.decrypt(ENCRYPTED_TEST_CREDENTIAL));
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode(credential);
        assertTrue(encoder.matches(credential, hash));
    }
}
