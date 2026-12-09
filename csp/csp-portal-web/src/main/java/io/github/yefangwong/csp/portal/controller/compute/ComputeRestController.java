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

import common.api.ApiResult;
import io.github.yefangwong.csp.portal.compute.dto.*;
import io.github.yefangwong.csp.portal.compute.facade.ComputeResourceFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.yefangwong.csp.common.context.GlobalContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * AI 算力資源管理 RESTful API 控制器（Community 開源版）。
 * 嚴格使用強型別 DTO，禁止裸 Map 穿越邊界。
 */
@RestController
@RequestMapping("/api/v1/compute")
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'system:management')")
@Tag(name = "AI Compute Resource Management", description = "AI 算力資源盤點、QoS 監控、告警手動路由與用量統計 (Community)")
public class ComputeRestController {

    private final ComputeResourceFacade facade;

    public ComputeRestController(ComputeResourceFacade facade) {
        this.facade = facade;
    }

    @GetMapping("/nodes")
    @Operation(summary = "查詢算力資源盤點清單與 KPI 摘要")
    public ApiResult<ComputeInventoryResponse> listNodes(
            @RequestParam(value = "nodeType", required = false) String nodeType,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "keyword", required = false) String keyword,
            Authentication auth,
            HttpServletRequest request) {
        return facade.listNodes(buildContext(auth, request), nodeType, status, keyword);
    }

    @PostMapping("/nodes")
    @Operation(summary = "新增算力節點")
    public ApiResult<ComputeNodeDTO> createNode(
            @RequestBody ComputeNodeSaveRequest payload,
            Authentication auth,
            HttpServletRequest request) {
        return facade.createNode(buildContext(auth, request), payload);
    }

    @PutMapping("/nodes/{id}")
    @Operation(summary = "更新算力節點設定")
    public ApiResult<ComputeNodeDTO> updateNode(
            @PathVariable("id") Long id,
            @RequestBody ComputeNodeSaveRequest payload,
            Authentication auth,
            HttpServletRequest request) {
        return facade.updateNode(buildContext(auth, request), id, payload);
    }

    @PatchMapping("/nodes/{id}/enabled")
    @Operation(summary = "啟用或停用算力節點")
    public ApiResult<ComputeNodeDTO> toggleEnabled(
            @PathVariable("id") Long id,
            @RequestParam("enabled") Boolean enabled,
            Authentication auth,
            HttpServletRequest request) {
        return facade.toggleEnabled(buildContext(auth, request), id, enabled);
    }

    @DeleteMapping("/nodes/{id}")
    @Operation(summary = "刪除算力節點")
    public ApiResult<ComputeNodeDTO> deleteNode(
            @PathVariable("id") Long id,
            Authentication auth,
            HttpServletRequest request) {
        return facade.deleteNode(buildContext(auth, request), id);
    }

    @PostMapping("/nodes/{id}/probe")
    @Operation(summary = "對單一算力節點執行即時健康探測")
    public ApiResult<List<ComputeProbeResultDTO>> probeOne(
            @PathVariable("id") Long id,
            Authentication auth,
            HttpServletRequest request) {
        return facade.probeNodes(buildContext(auth, request), id);
    }

    @PostMapping("/nodes/probe-all")
    @Operation(summary = "對所有已啟用算力節點執行一鍵全量健康探測")
    public ApiResult<List<ComputeProbeResultDTO>> probeAll(
            Authentication auth,
            HttpServletRequest request) {
        return facade.probeNodes(buildContext(auth, request), null);
    }

    @GetMapping("/qos")
    @Operation(summary = "查詢 24 小時即時效能與 QoS 監控摘要")
    public ApiResult<ComputeQosSummaryDTO> getQos(
            @RequestParam(value = "timeRange", required = false, defaultValue = "24H") String timeRange,
            Authentication auth,
            HttpServletRequest request) {
        return facade.getQosSummary(buildContext(auth, request), timeRange);
    }

    @GetMapping("/faults")
    @Operation(summary = "查詢告警事件清單與目前手動路由設定")
    public ApiResult<ComputeFaultsResponse> getFaults(
            Authentication auth,
            HttpServletRequest request) {
        return facade.getFaultsAndRouting(buildContext(auth, request));
    }

    @PostMapping("/routing/manual-switch")
    @Operation(summary = "Community 手動切換主力與備援算力節點（支援設為 NONE 零算力模式）")
    public ApiResult<ComputeFaultsResponse> manualSwitch(
            @RequestBody ComputeRouteSwitchRequest payload,
            Authentication auth,
            HttpServletRequest request) {
        return facade.manualSwitchRoute(buildContext(auth, request), payload);
    }

    @PatchMapping("/master-switch")
    @Operation(summary = "切換全域 AI 算力總開關（Default Zero-AI / Opt-in Mode，預設 OFF）")
    public ApiResult<ComputeFaultsResponse> toggleMasterSwitch(
            @RequestParam("enabled") Boolean enabled,
            Authentication auth,
            HttpServletRequest request) {
        return facade.toggleAiMasterSwitch(buildContext(auth, request), enabled);
    }

    @GetMapping("/usage")
    @Operation(summary = "查詢單專案／個人 Token 用量與月度預算水位")
    public ApiResult<ComputeUsageSummaryDTO> getUsage(
            @RequestParam(value = "billingPeriod", required = false) String billingPeriod,
            Authentication auth,
            HttpServletRequest request) {
        return facade.getUsageSummary(buildContext(auth, request), billingPeriod);
    }

    private GlobalContext buildContext(Authentication auth, HttpServletRequest request) {
        String email = (auth != null && auth.getName() != null) ? auth.getName() : "admin@cornelius.io";
        String clientIp = (request != null && request.getRemoteAddr() != null) ? request.getRemoteAddr() : "127.0.0.1";
        return GlobalContext.of(email, "CORNELIUS-BI", clientIp, "ROLE_ADMIN");
    }
}

