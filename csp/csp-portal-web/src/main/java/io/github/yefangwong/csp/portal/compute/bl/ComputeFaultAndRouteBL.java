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

package io.github.yefangwong.csp.portal.compute.bl;

import io.github.yefangwong.csp.portal.compute.core.ISqlExecutor;
import io.github.yefangwong.csp.portal.compute.core.TxSubmitter;
import io.github.yefangwong.csp.portal.compute.core.UnitOfWork;
import io.github.yefangwong.csp.portal.compute.dto.ComputeFaultsResponse;
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;
import io.github.yefangwong.csp.portal.compute.dto.ComputeRouteSwitchRequest;
import io.github.yefangwong.csp.portal.compute.spi.IComputeRoutingPolicy;
import net.yefangwong.csp.common.bl.BaseBL;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * ComputeFaultAndRouteBL - 異常事件紀錄查詢與 Community 手動路由切換 BL（100% 純 Java POJO）。
 */
public class ComputeFaultAndRouteBL extends BaseBL<ComputeFaultsResponse> {

    public static final String KEY_OPERATION = "operation";
    public static final String KEY_AI_ENABLED = "aiEnabled";
    public static final String OP_QUERY = "QUERY";
    public static final String OP_MANUAL_SWITCH = "MANUAL_SWITCH";
    public static final String OP_TOGGLE_AI_MASTER = "TOGGLE_AI_MASTER";

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String SELECT_NODES_SQL =
            "SELECT id, node_name, node_type, provider_type, endpoint_url, model_name, " +
            "status, latency_ms, is_primary, is_fallback, enabled, api_key_encrypted, " +
            "last_probed_at, remark FROM compute_resource_node ORDER BY is_primary DESC, id ASC";

    private static final String SELECT_EVENTS_SQL =
            "SELECT id, severity, occurred_at, node_name, summary, status " +
            "FROM compute_fault_event ORDER BY occurred_at DESC, id DESC LIMIT 50";

    private final ISqlExecutor sqlExecutor;
    private final TxSubmitter txSubmitter;
    private final IComputeRoutingPolicy routingPolicy;

    public ComputeFaultAndRouteBL(ISqlExecutor sqlExecutor,
                                  TxSubmitter txSubmitter,
                                  IComputeRoutingPolicy routingPolicy) {
        this.sqlExecutor = sqlExecutor;
        this.txSubmitter = txSubmitter;
        this.routingPolicy = routingPolicy;
    }

    @Override
    protected boolean validateInput(DataPipeline pipeline) {
        String op = pipeline.get(KEY_OPERATION, String.class);
        if (op == null || OP_QUERY.equals(op)) {
            return true;
        }
        if (OP_MANUAL_SWITCH.equals(op)) {
            ComputeRouteSwitchRequest req = pipeline.get(ComputeRouteSwitchRequest.class);
            if (req == null) {
                errors.addValidation("request", "切換路由請求不得為空");
                return false;
            }
            if (req.getPrimaryNodeId() != null && req.getFallbackNodeId() != null
                    && req.getPrimaryNodeId().equals(req.getFallbackNodeId())) {
                errors.addValidation("fallbackNodeId", "主力節點與備援節點不可相同");
                return false;
            }
            return true;
        }
        if (OP_TOGGLE_AI_MASTER.equals(op)) {
            Boolean aiEnabled = pipeline.get(KEY_AI_ENABLED, Boolean.class);
            if (aiEnabled == null) {
                errors.addValidation("aiEnabled", "必須指定 AI 總開關狀態 (true / false)");
                return false;
            }
            return true;
        }
        errors.addValidation("operation", "不支援的操作類型: " + op);
        return false;
    }

    @Override
    protected boolean verifyAuthority(DataPipeline pipeline) {
        GlobalContext ctx = pipeline.getContext();
        if (ctx == null || !ComputeNodeRowMapper.isAdminRole(ctx.getRole())) {
            errors.add("COMPUTE_FORBIDDEN", "僅限系統管理員操作告警與路由設定");
            return false;
        }
        return true;
    }

    @Override
    protected ComputeFaultsResponse executeBusiness(DataPipeline pipeline) {
        String op = pipeline.get(KEY_OPERATION, String.class);
        if (OP_TOGGLE_AI_MASTER.equals(op)) {
            Boolean aiEnabled = pipeline.get(KEY_AI_ENABLED, Boolean.class);
            performToggleAiMaster(Boolean.TRUE.equals(aiEnabled));
        } else if (OP_MANUAL_SWITCH.equals(op)) {
            ComputeRouteSwitchRequest req = pipeline.get(ComputeRouteSwitchRequest.class);
            performManualSwitch(req);
        }

        Boolean aiEnabled = ComputeNodeRowMapper.readAiMasterEnabled(sqlExecutor);
        List<ComputeNodeDTO> nodes = sqlExecutor.query(SELECT_NODES_SQL, ComputeNodeRowMapper.INSTANCE);
        List<ComputeFaultsResponse.FaultEvent> events = sqlExecutor.query(SELECT_EVENTS_SQL, rs -> {
            ComputeFaultsResponse.FaultEvent ev = new ComputeFaultsResponse.FaultEvent();
            ev.setId(rs.getLong("id"));
            ev.setSeverity(rs.getString("severity"));
            ev.setOccurredAt(rs.getString("occurred_at"));
            ev.setNodeName(rs.getString("node_name"));
            ev.setSummary(rs.getString("summary"));
            ev.setStatus(rs.getString("status"));
            return ev;
        });

        ComputeNodeDTO primary = Boolean.TRUE.equals(aiEnabled) ? routingPolicy.selectPrimaryNode(nodes) : null;
        ComputeNodeDTO fallback = null;
        for (ComputeNodeDTO n : nodes) {
            if (Boolean.TRUE.equals(n.getIsFallback())) {
                fallback = n;
                break;
            }
        }

        ComputeFaultsResponse resp = new ComputeFaultsResponse();
        resp.setAiComputeEnabled(aiEnabled);
        resp.setRoutingPolicyCode(routingPolicy.getPolicyCode());
        if (primary != null) {
            resp.setPrimaryNodeId(primary.getId());
            resp.setPrimaryNodeName(primary.getNodeName());
        } else {
            resp.setPrimaryNodeId(null);
            resp.setPrimaryNodeName("NONE");
        }
        if (fallback != null) {
            resp.setFallbackNodeId(fallback.getId());
            resp.setFallbackNodeName(fallback.getNodeName());
        }
        resp.setAvailableNodes(nodes);
        resp.setEvents(events);
        return resp;
    }

    private void performToggleAiMaster(boolean enable) {
        String now = LocalDateTime.now().format(TS_FMT);
        UnitOfWork uow = new UnitOfWork();
        uow.register(
                "INSERT INTO compute_runtime_config (config_key, config_value, updated_at) VALUES (?, ?, ?) " +
                "ON CONFLICT(config_key) DO UPDATE SET config_value = excluded.config_value, updated_at = excluded.updated_at",
                ComputeNodeRowMapper.CONFIG_KEY_AI_ENABLED,
                enable ? "true" : "false",
                now
        );
        if (!enable) {
            // 關閉 AI 總開關時同步將主力路由重置為 NONE，貫徹 Zero-AI 原則
            uow.register("UPDATE compute_resource_node SET is_primary = 0, updated_at = ?", now);
        }
        uow.register(
                "INSERT INTO compute_fault_event (severity, occurred_at, node_name, summary, status) VALUES (?, ?, ?, ?, ?)",
                "LOW",
                now,
                "SYSTEM",
                enable ? "管理員手動開啟 AI 算力總開關 (Opt-in Mode ON)" : "管理員關閉 AI 算力總開關 ➔ 恢復零 AI 算力模式 (NONE)",
                "RESOLVED"
        );
        txSubmitter.submit(uow);
    }

    private void performManualSwitch(ComputeRouteSwitchRequest req) {
        String now = LocalDateTime.now().format(TS_FMT);
        List<ComputeNodeDTO> nodes = sqlExecutor.query(SELECT_NODES_SQL, ComputeNodeRowMapper.INSTANCE);
        String primaryName = "NONE（零 AI 算力模式）";
        if (req.getPrimaryNodeId() != null) {
            primaryName = "#" + req.getPrimaryNodeId();
            for (ComputeNodeDTO n : nodes) {
                if (req.getPrimaryNodeId().equals(n.getId())) {
                    primaryName = n.getNodeName();
                    break;
                }
            }
        }

        UnitOfWork uow = new UnitOfWork();
        uow.register("UPDATE compute_resource_node SET is_primary = 0, is_fallback = 0, updated_at = ?", now);
        if (req.getPrimaryNodeId() != null) {
            uow.register("UPDATE compute_resource_node SET is_primary = 1, enabled = 1, updated_at = ? WHERE id = ?", now, req.getPrimaryNodeId());
        }
        if (req.getFallbackNodeId() != null) {
            uow.register("UPDATE compute_resource_node SET is_fallback = 1, updated_at = ? WHERE id = ?", now, req.getFallbackNodeId());
        }
        String reason = (req.getReason() != null && !req.getReason().trim().isEmpty())
                ? req.getReason().trim()
                : (req.getPrimaryNodeId() == null ? "手動切換回零 AI 算力模式 (NONE)" : "管理員手動切換主力算力節點");
        uow.register(
                "INSERT INTO compute_fault_event (severity, occurred_at, node_name, summary, status) VALUES (?, ?, ?, ?, ?)",
                "LOW", now, primaryName, "手動路由切換 ➔ " + primaryName + "（" + reason + "）", "RESOLVED"
        );
        txSubmitter.submit(uow);
    }
}

