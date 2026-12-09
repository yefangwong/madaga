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

import common.api.ApiResult;
import io.github.yefangwong.csp.portal.compute.core.ISqlExecutor;
import io.github.yefangwong.csp.portal.compute.core.SqlStatement;
import io.github.yefangwong.csp.portal.compute.core.TxSubmitter;
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;
import io.github.yefangwong.csp.portal.compute.dto.ComputeProbeResultDTO;
import io.github.yefangwong.csp.portal.compute.spi.IComputeResourceAdapter;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 純 JUnit 5 單元測試：ComputeHealthProbeBL（零 Spring 容器）。
 */
class ComputeHealthProbeBLTest {

    @Test
    void circuitOpenProbeLogsFaultEventAndUpdatesNode() {
        ComputeNodeDTO node = new ComputeNodeDTO();
        node.setId(4L);
        node.setNodeName("gpu-lab-node-02");
        node.setEndpointUrl("http://192.168.1.50:8000");

        ISqlExecutor exec = new ISqlExecutor() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                if (sql.contains("compute_runtime_config")) {
                    return (List<T>) Collections.singletonList("true");
                }
                return (List<T>) Collections.singletonList(node);
            }
        };

        List<SqlStatement> statements = new ArrayList<>();
        TxSubmitter tx = uow -> {
            statements.addAll(uow.getStatements());
            return uow.getStatements().size();
        };

        IComputeResourceAdapter failingAdapter = target -> {
            ComputeProbeResultDTO r = new ComputeProbeResultDTO();
            r.setNodeId(target.getId());
            r.setNodeName(target.getNodeName());
            r.setStatus("CIRCUIT_OPEN");
            r.setLatencyMs(5000);
            r.setReachable(false);
            r.setMessage("連線逾時");
            r.setProbedAt("2026-12-09 12:00:00");
            return r;
        };

        ComputeHealthProbeBL bl = new ComputeHealthProbeBL(exec, tx, failingAdapter);
        DataPipeline pipeline = DataPipeline.create().setContext(
                GlobalContext.of("admin@cornelius.io", "DEFAULT", "127.0.0.1", "ROLE_ADMIN")
        ).put(ComputeHealthProbeBL.KEY_NODE_ID, 4L);

        ApiResult<List<ComputeProbeResultDTO>> result = bl.process(pipeline, "COMPUTE_PROBE");

        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().size());
        assertEquals("CIRCUIT_OPEN", result.getData().get(0).getStatus());
        // 1 UPDATE compute_resource_node + 1 INSERT compute_fault_event
        assertEquals(2, statements.size());
        assertTrue(statements.get(1).getSql().contains("INSERT INTO compute_fault_event"));
    }

    @Test
    void probeIsBlockedWhenAiMasterSwitchIsOff() {
        ISqlExecutor exec = new ISqlExecutor() {
            @Override
            public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                return Collections.emptyList(); // 預設為 OFF
            }
        };

        IComputeResourceAdapter neverCalledAdapter = target -> {
            fail("Zero-AI 模式下不得觸發實際節點探測");
            return null;
        };

        ComputeHealthProbeBL bl = new ComputeHealthProbeBL(exec, uow -> 0, neverCalledAdapter);
        DataPipeline pipeline = DataPipeline.create().setContext(
                GlobalContext.of("admin@cornelius.io", "DEFAULT", "127.0.0.1", "ROLE_ADMIN")
        );

        ApiResult<List<ComputeProbeResultDTO>> result = bl.process(pipeline, "COMPUTE_PROBE_ALL");
        assertFalse(result.isSuccess());
        assertEquals(400, result.getCode());
    }
}

