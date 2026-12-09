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
 * 告警中心與手動路由切換回應 DTO（Community 版）。
 */
public class ComputeFaultsResponse {

    private Boolean aiComputeEnabled;
    private String routingPolicyCode;
    private Long primaryNodeId;
    private String primaryNodeName;
    private Long fallbackNodeId;
    private String fallbackNodeName;
    private List<ComputeNodeDTO> availableNodes;
    private List<FaultEvent> events;

    public Boolean getAiComputeEnabled() {
        return aiComputeEnabled;
    }

    public void setAiComputeEnabled(Boolean aiComputeEnabled) {
        this.aiComputeEnabled = aiComputeEnabled;
    }

    public static class FaultEvent {
        private Long id;
        private String severity; // HIGH | MEDIUM | LOW
        private String occurredAt;
        private String nodeName;
        private String summary;
        private String status;   // CIRCUIT_OPEN | WATCHING | RESOLVED

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getSeverity() {
            return severity;
        }

        public void setSeverity(String severity) {
            this.severity = severity;
        }

        public String getOccurredAt() {
            return occurredAt;
        }

        public void setOccurredAt(String occurredAt) {
            this.occurredAt = occurredAt;
        }

        public String getNodeName() {
            return nodeName;
        }

        public void setNodeName(String nodeName) {
            this.nodeName = nodeName;
        }

        public String getSummary() {
            return summary;
        }

        public void setSummary(String summary) {
            this.summary = summary;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }

    public String getRoutingPolicyCode() {
        return routingPolicyCode;
    }

    public void setRoutingPolicyCode(String routingPolicyCode) {
        this.routingPolicyCode = routingPolicyCode;
    }

    public Long getPrimaryNodeId() {
        return primaryNodeId;
    }

    public void setPrimaryNodeId(Long primaryNodeId) {
        this.primaryNodeId = primaryNodeId;
    }

    public String getPrimaryNodeName() {
        return primaryNodeName;
    }

    public void setPrimaryNodeName(String primaryNodeName) {
        this.primaryNodeName = primaryNodeName;
    }

    public Long getFallbackNodeId() {
        return fallbackNodeId;
    }

    public void setFallbackNodeId(Long fallbackNodeId) {
        this.fallbackNodeId = fallbackNodeId;
    }

    public String getFallbackNodeName() {
        return fallbackNodeName;
    }

    public void setFallbackNodeName(String fallbackNodeName) {
        this.fallbackNodeName = fallbackNodeName;
    }

    public List<ComputeNodeDTO> getAvailableNodes() {
        return availableNodes;
    }

    public void setAvailableNodes(List<ComputeNodeDTO> availableNodes) {
        this.availableNodes = availableNodes;
    }

    public List<FaultEvent> getEvents() {
        return events;
    }

    public void setEvents(List<FaultEvent> events) {
        this.events = events;
    }
}

