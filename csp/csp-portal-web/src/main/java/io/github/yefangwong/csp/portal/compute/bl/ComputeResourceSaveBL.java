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

import com.dehongfang.csp.base.util.EncryptUtil;
import io.github.yefangwong.csp.portal.compute.core.ISqlExecutor;
import io.github.yefangwong.csp.portal.compute.core.TxSubmitter;
import io.github.yefangwong.csp.portal.compute.core.UnitOfWork;
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeSaveRequest;
import net.yefangwong.csp.common.bl.BaseBL;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * ComputeResourceSaveBL - AI 算力節點新增／編輯／啟停／刪除 BL（100% 純 Java POJO）。
 * 透過 UnitOfWork 收集變更並委由 TxSubmitter 於單一事務內提交。
 */
public class ComputeResourceSaveBL extends BaseBL<ComputeNodeDTO> {

    public static final String KEY_OPERATION = "operation";
    public static final String KEY_NODE_ID = "nodeId";
    public static final String KEY_ENABLED = "enabled";

    public static final String OP_CREATE = "CREATE";
    public static final String OP_UPDATE = "UPDATE";
    public static final String OP_TOGGLE_ENABLE = "TOGGLE_ENABLE";
    public static final String OP_DELETE = "DELETE";

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ISqlExecutor sqlExecutor;
    private final TxSubmitter txSubmitter;

    public ComputeResourceSaveBL(ISqlExecutor sqlExecutor, TxSubmitter txSubmitter) {
        this.sqlExecutor = sqlExecutor;
        this.txSubmitter = txSubmitter;
    }

    @Override
    protected boolean validateInput(DataPipeline pipeline) {
        String op = pipeline.get(KEY_OPERATION, String.class);
        if (op == null || op.trim().isEmpty()) {
            errors.addValidation("operation", "缺少操作類型 (CREATE / UPDATE / TOGGLE_ENABLE / DELETE)");
            return false;
        }
        if (OP_CREATE.equals(op) || OP_UPDATE.equals(op)) {
            ComputeNodeSaveRequest req = pipeline.get(ComputeNodeSaveRequest.class);
            if (req == null) {
                errors.addValidation("request", "節點資料不得為空");
                return false;
            }
            if (OP_UPDATE.equals(op) && req.getId() == null) {
                errors.addValidation("id", "編輯節點必須提供節點 ID");
                return false;
            }
            if (isBlank(req.getNodeName())) {
                errors.addValidation("nodeName", "節點名稱為必填");
                return false;
            }
            if (isBlank(req.getNodeType())) {
                errors.addValidation("nodeType", "節點類型為必填 (ON_PREM / CLOUD / EDGE)");
                return false;
            }
            if (isBlank(req.getProviderType())) {
                errors.addValidation("providerType", "供應器類型為必填 (OLLAMA / OPENAI_COMPATIBLE / VLLM)");
                return false;
            }
            if (isBlank(req.getEndpointUrl())
                    || (!req.getEndpointUrl().startsWith("http://") && !req.getEndpointUrl().startsWith("https://"))) {
                errors.addValidation("endpointUrl", "端點 URL 必須以 http:// 或 https:// 開頭");
                return false;
            }
            if (isBlank(req.getModelName())) {
                errors.addValidation("modelName", "模型名稱為必填");
                return false;
            }
            return true;
        }
        if (OP_TOGGLE_ENABLE.equals(op)) {
            Long nodeId = pipeline.get(KEY_NODE_ID, Long.class);
            Boolean enabled = pipeline.get(KEY_ENABLED, Boolean.class);
            if (nodeId == null || enabled == null) {
                errors.addValidation("nodeId", "啟停操作必須提供 nodeId 與 enabled 狀態");
                return false;
            }
            return true;
        }
        if (OP_DELETE.equals(op)) {
            Long nodeId = pipeline.get(KEY_NODE_ID, Long.class);
            if (nodeId == null) {
                errors.addValidation("nodeId", "刪除操作必須提供 nodeId");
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
            errors.add("COMPUTE_FORBIDDEN", "僅限系統管理員異動 AI 算力節點");
            return false;
        }
        return true;
    }

    @Override
    protected ComputeNodeDTO executeBusiness(DataPipeline pipeline) {
        String op = pipeline.get(KEY_OPERATION, String.class);
        String now = LocalDateTime.now().format(TS_FMT);
        UnitOfWork uow = new UnitOfWork();

        if (OP_CREATE.equals(op)) {
            ComputeNodeSaveRequest req = pipeline.get(ComputeNodeSaveRequest.class);
            String encryptedKey = encryptIfPresent(req.getApiKey());
            int enabledInt = Boolean.FALSE.equals(req.getEnabled()) ? 0 : 1;
            String initialStatus = enabledInt == 1 ? "OK" : "DISABLED";

            uow.register(
                    "INSERT INTO compute_resource_node " +
                    "(node_name, node_type, provider_type, endpoint_url, model_name, api_key_encrypted, " +
                    "status, latency_ms, is_primary, is_fallback, enabled, last_probed_at, remark, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, 0, ?, ?, ?, ?, ?)",
                    req.getNodeName().trim(),
                    req.getNodeType().trim().toUpperCase(),
                    req.getProviderType().trim().toUpperCase(),
                    req.getEndpointUrl().trim(),
                    req.getModelName().trim(),
                    encryptedKey,
                    initialStatus,
                    null,
                    enabledInt,
                    null,
                    req.getRemark() != null ? req.getRemark().trim() : "",
                    now,
                    now
            );
            txSubmitter.submit(uow);
            return findByName(req.getNodeName().trim());
        }

        if (OP_UPDATE.equals(op)) {
            ComputeNodeSaveRequest req = pipeline.get(ComputeNodeSaveRequest.class);
            int enabledInt = Boolean.FALSE.equals(req.getEnabled()) ? 0 : 1;
            if (!isBlank(req.getApiKey())) {
                String encryptedKey = String.valueOf(EncryptUtil.encrypt(req.getApiKey().trim()));
                uow.register(
                        "UPDATE compute_resource_node SET node_name = ?, node_type = ?, provider_type = ?, " +
                        "endpoint_url = ?, model_name = ?, api_key_encrypted = ?, enabled = ?, " +
                        "status = CASE WHEN ? = 0 THEN 'DISABLED' WHEN status = 'DISABLED' THEN 'OK' ELSE status END, " +
                        "remark = ?, updated_at = ? WHERE id = ?",
                        req.getNodeName().trim(),
                        req.getNodeType().trim().toUpperCase(),
                        req.getProviderType().trim().toUpperCase(),
                        req.getEndpointUrl().trim(),
                        req.getModelName().trim(),
                        encryptedKey,
                        enabledInt,
                        enabledInt,
                        req.getRemark() != null ? req.getRemark().trim() : "",
                        now,
                        req.getId()
                );
            } else {
                uow.register(
                        "UPDATE compute_resource_node SET node_name = ?, node_type = ?, provider_type = ?, " +
                        "endpoint_url = ?, model_name = ?, enabled = ?, " +
                        "status = CASE WHEN ? = 0 THEN 'DISABLED' WHEN status = 'DISABLED' THEN 'OK' ELSE status END, " +
                        "remark = ?, updated_at = ? WHERE id = ?",
                        req.getNodeName().trim(),
                        req.getNodeType().trim().toUpperCase(),
                        req.getProviderType().trim().toUpperCase(),
                        req.getEndpointUrl().trim(),
                        req.getModelName().trim(),
                        enabledInt,
                        enabledInt,
                        req.getRemark() != null ? req.getRemark().trim() : "",
                        now,
                        req.getId()
                );
            }
            txSubmitter.submit(uow);
            return findById(req.getId());
        }

        if (OP_TOGGLE_ENABLE.equals(op)) {
            Long nodeId = pipeline.get(KEY_NODE_ID, Long.class);
            Boolean enabled = pipeline.get(KEY_ENABLED, Boolean.class);
            int enabledInt = Boolean.TRUE.equals(enabled) ? 1 : 0;
            String nextStatus = enabledInt == 1 ? "OK" : "DISABLED";
            uow.register(
                    "UPDATE compute_resource_node SET enabled = ?, status = ?, updated_at = ? WHERE id = ?",
                    enabledInt, nextStatus, now, nodeId
            );
            txSubmitter.submit(uow);
            return findById(nodeId);
        }

        Long deleteId = pipeline.get(KEY_NODE_ID, Long.class);
        ComputeNodeDTO existing = findById(deleteId);
        uow.register("DELETE FROM compute_resource_node WHERE id = ?", deleteId);
        txSubmitter.submit(uow);
        return existing;
    }

    private ComputeNodeDTO findById(Long id) {
        List<ComputeNodeDTO> rows = sqlExecutor.query(
                "SELECT id, node_name, node_type, provider_type, endpoint_url, model_name, " +
                "status, latency_ms, is_primary, is_fallback, enabled, api_key_encrypted, " +
                "last_probed_at, remark FROM compute_resource_node WHERE id = ?",
                ComputeNodeRowMapper.INSTANCE,
                id
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    private ComputeNodeDTO findByName(String nodeName) {
        List<ComputeNodeDTO> rows = sqlExecutor.query(
                "SELECT id, node_name, node_type, provider_type, endpoint_url, model_name, " +
                "status, latency_ms, is_primary, is_fallback, enabled, api_key_encrypted, " +
                "last_probed_at, remark FROM compute_resource_node WHERE node_name = ? ORDER BY id DESC",
                ComputeNodeRowMapper.INSTANCE,
                nodeName
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    private String encryptIfPresent(String apiKey) {
        if (isBlank(apiKey)) {
            return "";
        }
        return String.valueOf(EncryptUtil.encrypt(apiKey.trim()));
    }

    private boolean isBlank(String val) {
        return val == null || val.trim().isEmpty();
    }
}

