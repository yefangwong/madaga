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

package io.github.yefangwong.csp.portal.compute.spi;

import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;

import java.util.List;

/**
 * Open-Core SPI：AI 算力路由策略介面。
 * Community 版內建 ManualRoutingPolicy；進階自動 Failover 與多租戶配額策略可透由本 SPI 外掛擴充。
 */
public interface IComputeRoutingPolicy {

    /**
     * 取得策略代碼（例如 MANUAL）。
     */
    String getPolicyCode();

    /**
     * 依策略選出目前應服務之主力節點。
     */
    ComputeNodeDTO selectPrimaryNode(List<ComputeNodeDTO> nodes);
}

