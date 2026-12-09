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

/**
 * Community 版手動切換主力／備援節點請求 DTO。
 */
public class ComputeRouteSwitchRequest {

    private Long primaryNodeId;
    private Long fallbackNodeId;
    private String reason;

    public Long getPrimaryNodeId() {
        return primaryNodeId;
    }

    public void setPrimaryNodeId(Long primaryNodeId) {
        this.primaryNodeId = primaryNodeId;
    }

    public Long getFallbackNodeId() {
        return fallbackNodeId;
    }

    public void setFallbackNodeId(Long fallbackNodeId) {
        this.fallbackNodeId = fallbackNodeId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

