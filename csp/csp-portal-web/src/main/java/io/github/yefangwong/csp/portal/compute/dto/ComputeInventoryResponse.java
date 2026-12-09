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

package io.github.yefangwong.csp.portal.compute.dto;

import java.util.List;

/**
 * 算力資源盤點回應 DTO（KPI 摘要 + 節點清單）。
 */
public class ComputeInventoryResponse {

    private Boolean aiComputeEnabled;
    private Integer totalCount;
    private Integer healthyCount;
    private Integer degradedCount;
    private Integer circuitOpenCount;
    private List<ComputeNodeDTO> nodes;

    public Boolean getAiComputeEnabled() {
        return aiComputeEnabled;
    }

    public void setAiComputeEnabled(Boolean aiComputeEnabled) {
        this.aiComputeEnabled = aiComputeEnabled;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public Integer getHealthyCount() {
        return healthyCount;
    }

    public void setHealthyCount(Integer healthyCount) {
        this.healthyCount = healthyCount;
    }

    public Integer getDegradedCount() {
        return degradedCount;
    }

    public void setDegradedCount(Integer degradedCount) {
        this.degradedCount = degradedCount;
    }

    public Integer getCircuitOpenCount() {
        return circuitOpenCount;
    }

    public void setCircuitOpenCount(Integer circuitOpenCount) {
        this.circuitOpenCount = circuitOpenCount;
    }

    public List<ComputeNodeDTO> getNodes() {
        return nodes;
    }

    public void setNodes(List<ComputeNodeDTO> nodes) {
        this.nodes = nodes;
    }
}

