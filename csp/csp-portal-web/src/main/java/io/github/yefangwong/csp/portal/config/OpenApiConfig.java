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

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * 安全的 OpenAPI 3 / Swagger UI 配置。
 * 僅於 dev profile 啟用，並由 SecurityConfig 限制僅已登入之系統管理員存取。
 */
@Configuration
@Profile("dev")
public class OpenApiConfig {

    public static final String SESSION_SECURITY_SCHEME = "sessionCookieAuth";

    @Bean
    public OpenAPI cspPortalOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Madaga CSP Portal API")
                        .description("Cornelius Service Platform Portal REST API 文件（僅限 dev 環境與管理員存取）")
                        .version("v1")
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .addSecurityItem(new SecurityRequirement().addList(SESSION_SECURITY_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(SESSION_SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("JSESSIONID")
                                .description("透過 /auth/signUp 以管理員帳號登入後取得之 Session Cookie")));
    }

    @Bean
    public GroupedOpenApi cspPortalApiGroup() {
        return GroupedOpenApi.builder()
                .group("csp-portal-api")
                .pathsToMatch("/api/**", "/sysUser/**", "/contact/**")
                .pathsToExclude("/test/**")
                .build();
    }
}

