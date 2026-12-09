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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * ComputeViewController 對稱單元測試（純 JUnit 5）。
 */
class ComputeViewControllerTest {

    @Test
    void returnsExpectedTemplateNames() {
        ComputeViewController controller = new ComputeViewController();
        assertEquals("compute/inventory", controller.inventoryPage());
        assertEquals("compute/qos", controller.qosPage());
        assertEquals("compute/faults", controller.faultsPage());
        assertEquals("compute/usage", controller.usagePage());
    }
}

