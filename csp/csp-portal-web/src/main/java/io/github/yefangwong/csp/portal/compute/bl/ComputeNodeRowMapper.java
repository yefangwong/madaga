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
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * 算力節點資料列共用對應器（純 Java，絕不回傳明文 API Key）。
 */
public final class ComputeNodeRowMapper implements ISqlExecutor.RowReader<ComputeNodeDTO> {

    public static final String CONFIG_KEY_AI_ENABLED = "ai_compute_enabled";
    public static final String SELECT_AI_MASTER_SQL =
            "SELECT config_value FROM compute_runtime_config WHERE config_key = ?";

    public static final ComputeNodeRowMapper INSTANCE = new ComputeNodeRowMapper();

    private ComputeNodeRowMapper() {
    }

    @Override
    public ComputeNodeDTO read(ResultSet rs) throws SQLException {
        ComputeNodeDTO dto = new ComputeNodeDTO();
        dto.setId(rs.getLong("id"));
        dto.setNodeName(rs.getString("node_name"));
        dto.setNodeType(rs.getString("node_type"));
        dto.setProviderType(rs.getString("provider_type"));
        dto.setEndpointUrl(rs.getString("endpoint_url"));
        dto.setModelName(rs.getString("model_name"));
        dto.setStatus(rs.getString("status"));
        int latency = rs.getInt("latency_ms");
        dto.setLatencyMs(rs.wasNull() ? null : latency);
        dto.setIsPrimary(rs.getInt("is_primary") == 1);
        dto.setIsFallback(rs.getInt("is_fallback") == 1);
        dto.setEnabled(rs.getInt("enabled") == 1);
        String encKey = rs.getString("api_key_encrypted");
        dto.setHasApiKey(encKey != null && !encKey.trim().isEmpty());
        dto.setLastProbedAt(rs.getString("last_probed_at"));
        dto.setRemark(rs.getString("remark"));
        return dto;
    }

    public static boolean isAdminRole(String role) {
        if (role == null) {
            return false;
        }
        String r = role.trim().toUpperCase();
        return "ADMIN".equals(r) || "ROLE_ADMIN".equals(r) || "SYSTEM:MANAGEMENT".equals(r);
    }

    /**
     * 讀取全域 AI 算力總開關狀態（Default Zero-AI 原則：預設或查無設定時一律回傳 Boolean.FALSE）。
     */
    public static Boolean readAiMasterEnabled(ISqlExecutor sqlExecutor) {
        if (sqlExecutor == null) {
            return Boolean.FALSE;
        }
        List<String> rows = sqlExecutor.query(SELECT_AI_MASTER_SQL, rs -> rs.getString("config_value"), CONFIG_KEY_AI_ENABLED);
        if (rows == null || rows.isEmpty()) {
            return Boolean.FALSE;
        }
        return Boolean.valueOf("true".equalsIgnoreCase(rows.get(0)));
    }
}

