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

package io.github.yefangwong.csp.portal.controller.compute;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * AI 算力資源管理模組視圖控制器（Community 開源版 4 大核心視圖）。
 * 僅限已登入之系統管理員存取。
 */
@Controller
@RequestMapping("/manage/compute")
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'system:management')")
public class ComputeViewController {

    @GetMapping("/inventory")
    public String inventoryPage() {
        return "compute/inventory";
    }

    @GetMapping("/qos")
    public String qosPage() {
        return "compute/qos";
    }

    @GetMapping("/faults")
    public String faultsPage() {
        return "compute/faults";
    }

    @GetMapping("/usage")
    public String usagePage() {
        return "compute/usage";
    }
}

