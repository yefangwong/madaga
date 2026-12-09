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
 * Community 開源版預設手動路由策略（遵守 Default Zero-AI 原則）：
 * 僅回傳明確標記為 isPrimary=true 且啟用中之節點；未指定時嚴格回傳 null（代表主力路由 = NONE）。
 */
public class ManualRoutingPolicy implements IComputeRoutingPolicy {

    @Override
    public String getPolicyCode() {
        return "MANUAL";
    }

    @Override
    public ComputeNodeDTO selectPrimaryNode(List<ComputeNodeDTO> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return null;
        }
        for (ComputeNodeDTO node : nodes) {
            if (Boolean.TRUE.equals(node.getIsPrimary()) && Boolean.TRUE.equals(node.getEnabled())) {
                return node;
            }
        }
        return null;
    }
}

