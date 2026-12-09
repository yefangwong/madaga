/*
 * Copyright 2026 yefangwong(https://github.com/yefangwong)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.yefangwong.csp.portal.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 純 JUnit 5 單元測試：驗證 I18nConfig 預設英文語系與雙語訊息檔 Key 完整性。
 */
class I18nConfigTest {

    @Test
    void defaultsToEnglishAndUsesLangParam() {
        I18nConfig config = new I18nConfig();
        LocaleResolver resolver = config.localeResolver();
        LocaleChangeInterceptor interceptor = config.localeChangeInterceptor();

        MockHttpServletRequest req = new MockHttpServletRequest();
        assertEquals(Locale.ENGLISH, resolver.resolveLocale(req));
        assertEquals("lang", interceptor.getParamName());
    }

    @Test
    void englishAndTraditionalChineseBundlesHaveMatchingKeys() throws Exception {
        Properties enProps = loadBundle("/i18n/messages.properties");
        Properties zhProps = loadBundle("/i18n/messages_zh_TW.properties");

        assertFalse(enProps.isEmpty());
        assertEquals(enProps.keySet(), zhProps.keySet(), "英文與繁體中文訊息檔的 key 必須完全一致");
        for (String key : enProps.stringPropertyNames()) {
            assertFalse(enProps.getProperty(key).trim().isEmpty(), "Missing EN value for " + key);
            assertFalse(zhProps.getProperty(key).trim().isEmpty(), "Missing zh_TW value for " + key);
        }
    }

    private Properties loadBundle(String classpathLocation) throws Exception {
        Properties props = new Properties();
        try (InputStream in = getClass().getResourceAsStream(classpathLocation)) {
            assertNotNull(in, "Resource not found: " + classpathLocation);
            props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return props;
    }
}

