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
import io.github.yefangwong.csp.portal.compute.dto.ComputeInventoryResponse;
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;
import net.yefangwong.csp.common.bl.BaseBL;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;

import java.util.ArrayList;
import java.util.List;

/**
 * ComputeResourceListBL - AI 算力資源盤點查詢 BL（100% 純 Java POJO）。
 */
public class ComputeResourceListBL extends BaseBL<ComputeInventoryResponse> {

    public static final String KEY_NODE_TYPE = "nodeType";
    public static final String KEY_STATUS = "status";
    public static final String KEY_KEYWORD = "keyword";

    private static final String SELECT_ALL_SQL =
            "SELECT id, node_name, node_type, provider_type, endpoint_url, model_name, " +
            "status, latency_ms, is_primary, is_fallback, enabled, api_key_encrypted, " +
            "last_probed_at, remark FROM compute_resource_node ORDER BY is_primary DESC, id ASC";

    private final ISqlExecutor sqlExecutor;

    public ComputeResourceListBL(ISqlExecutor sqlExecutor) {
        this.sqlExecutor = sqlExecutor;
    }

    @Override
    protected boolean validateInput(DataPipeline pipeline) {
        if (sqlExecutor == null) {
            errors.add("COMPUTE_INIT_ERR", "SQL 執行器未初始化");
            return false;
        }
        return true;
    }

    @Override
    protected boolean verifyAuthority(DataPipeline pipeline) {
        GlobalContext ctx = pipeline.getContext();
        if (ctx == null || !ComputeNodeRowMapper.isAdminRole(ctx.getRole())) {
            errors.add("COMPUTE_FORBIDDEN", "僅限系統管理員存取 AI 算力資源盤點");
            return false;
        }
        return true;
    }

    @Override
    protected ComputeInventoryResponse executeBusiness(DataPipeline pipeline) {
        List<ComputeNodeDTO> allNodes = sqlExecutor.query(SELECT_ALL_SQL, ComputeNodeRowMapper.INSTANCE);
        String nodeTypeFilter = trimToNull(pipeline.get(KEY_NODE_TYPE, String.class));
        String statusFilter = trimToNull(pipeline.get(KEY_STATUS, String.class));
        String keywordFilter = trimToNull(pipeline.get(KEY_KEYWORD, String.class));

        int healthy = 0;
        int degraded = 0;
        int circuitOpen = 0;
        List<ComputeNodeDTO> filtered = new ArrayList<>();

        for (ComputeNodeDTO node : allNodes) {
            String status = node.getStatus() == null ? "OK" : node.getStatus();
            if ("OK".equalsIgnoreCase(status) && Boolean.TRUE.equals(node.getEnabled())) {
                healthy++;
            } else if ("DEGRADED".equalsIgnoreCase(status)) {
                degraded++;
            } else if ("CIRCUIT_OPEN".equalsIgnoreCase(status)) {
                circuitOpen++;
            }

            if (matchesFilter(node, nodeTypeFilter, statusFilter, keywordFilter)) {
                filtered.add(node);
            }
        }

        ComputeInventoryResponse resp = new ComputeInventoryResponse();
        resp.setAiComputeEnabled(ComputeNodeRowMapper.readAiMasterEnabled(sqlExecutor));
        resp.setTotalCount(allNodes.size());
        resp.setHealthyCount(healthy);
        resp.setDegradedCount(degraded);
        resp.setCircuitOpenCount(circuitOpen);
        resp.setNodes(filtered);
        return resp;
    }

    private boolean matchesFilter(ComputeNodeDTO node, String nodeType, String status, String keyword) {
        if (nodeType != null && !"ALL".equalsIgnoreCase(nodeType)
                && !nodeType.equalsIgnoreCase(node.getNodeType())) {
            return false;
        }
        if (status != null && !"ALL".equalsIgnoreCase(status)
                && !status.equalsIgnoreCase(node.getStatus())) {
            return false;
        }
        if (keyword != null) {
            String kw = keyword.toLowerCase();
            String name = node.getNodeName() != null ? node.getNodeName().toLowerCase() : "";
            String model = node.getModelName() != null ? node.getModelName().toLowerCase() : "";
            String endpoint = node.getEndpointUrl() != null ? node.getEndpointUrl().toLowerCase() : "";
            return name.contains(kw) || model.contains(kw) || endpoint.contains(kw);
        }
        return true;
    }

    private String trimToNull(String val) {
        if (val == null) {
            return null;
        }
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

