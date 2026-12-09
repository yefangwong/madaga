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
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;
import io.github.yefangwong.csp.portal.compute.dto.ComputeProbeResultDTO;
import io.github.yefangwong.csp.portal.compute.spi.IComputeResourceAdapter;
import net.yefangwong.csp.common.bl.BaseBL;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;

import java.util.ArrayList;
import java.util.List;

/**
 * ComputeHealthProbeBL - 算力節點健康探測 BL（支援單節點與全量探測，100% 純 Java POJO）。
 */
public class ComputeHealthProbeBL extends BaseBL<List<ComputeProbeResultDTO>> {

    public static final String KEY_NODE_ID = "nodeId";

    private static final String SELECT_ALL_ENABLED_SQL =
            "SELECT id, node_name, node_type, provider_type, endpoint_url, model_name, " +
            "status, latency_ms, is_primary, is_fallback, enabled, api_key_encrypted, " +
            "last_probed_at, remark FROM compute_resource_node WHERE enabled = 1 ORDER BY id ASC";

    private static final String SELECT_BY_ID_SQL =
            "SELECT id, node_name, node_type, provider_type, endpoint_url, model_name, " +
            "status, latency_ms, is_primary, is_fallback, enabled, api_key_encrypted, " +
            "last_probed_at, remark FROM compute_resource_node WHERE id = ?";

    private final ISqlExecutor sqlExecutor;
    private final TxSubmitter txSubmitter;
    private final IComputeResourceAdapter adapter;

    public ComputeHealthProbeBL(ISqlExecutor sqlExecutor,
                                TxSubmitter txSubmitter,
                                IComputeResourceAdapter adapter) {
        this.sqlExecutor = sqlExecutor;
        this.txSubmitter = txSubmitter;
        this.adapter = adapter;
    }

    @Override
    protected boolean validateInput(DataPipeline pipeline) {
        if (sqlExecutor == null || txSubmitter == null || adapter == null) {
            errors.add("COMPUTE_INIT_ERR", "健康探測元件未完整初始化");
            return false;
        }
        if (!Boolean.TRUE.equals(ComputeNodeRowMapper.readAiMasterEnabled(sqlExecutor))) {
            errors.add("COMPUTE_ZERO_AI_OFF", "目前為預設零 AI 算力模式 (OFF)，請先手動開啟 AI 總開關後再執行健康探測");
            return false;
        }
        return true;
    }

    @Override
    protected boolean verifyAuthority(DataPipeline pipeline) {
        GlobalContext ctx = pipeline.getContext();
        if (ctx == null || !ComputeNodeRowMapper.isAdminRole(ctx.getRole())) {
            errors.add("COMPUTE_FORBIDDEN", "僅限系統管理員執行算力健康探測");
            return false;
        }
        return true;
    }

    @Override
    protected List<ComputeProbeResultDTO> executeBusiness(DataPipeline pipeline) {
        Long nodeId = pipeline.get(KEY_NODE_ID, Long.class);
        List<ComputeNodeDTO> targets = (nodeId != null)
                ? sqlExecutor.query(SELECT_BY_ID_SQL, ComputeNodeRowMapper.INSTANCE, nodeId)
                : sqlExecutor.query(SELECT_ALL_ENABLED_SQL, ComputeNodeRowMapper.INSTANCE);

        List<ComputeProbeResultDTO> results = new ArrayList<>();
        UnitOfWork uow = new UnitOfWork();

        for (ComputeNodeDTO node : targets) {
            ComputeProbeResultDTO probe = adapter.probe(node);
            results.add(probe);

            uow.register(
                    "UPDATE compute_resource_node SET status = ?, latency_ms = ?, last_probed_at = ?, updated_at = ? WHERE id = ?",
                    probe.getStatus(),
                    probe.getLatencyMs(),
                    probe.getProbedAt(),
                    probe.getProbedAt(),
                    node.getId()
            );

            if ("CIRCUIT_OPEN".equals(probe.getStatus()) || "DEGRADED".equals(probe.getStatus())) {
                String severity = "CIRCUIT_OPEN".equals(probe.getStatus()) ? "HIGH" : "MEDIUM";
                String eventStatus = "CIRCUIT_OPEN".equals(probe.getStatus()) ? "CIRCUIT_OPEN" : "WATCHING";
                String summary = "健康探測異常: " + probe.getMessage();
                uow.register(
                        "INSERT INTO compute_fault_event (severity, occurred_at, node_name, summary, status) VALUES (?, ?, ?, ?, ?)",
                        severity,
                        probe.getProbedAt(),
                        node.getNodeName(),
                        summary,
                        eventStatus
                );
            }
        }

        if (!Boolean.TRUE.equals(uow.isEmpty())) {
            txSubmitter.submit(uow);
        }
        return results;
    }
}

