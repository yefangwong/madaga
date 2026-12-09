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
import io.github.yefangwong.csp.portal.compute.dto.ComputeFaultsResponse;
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;
import io.github.yefangwong.csp.portal.compute.dto.ComputeRouteSwitchRequest;
import io.github.yefangwong.csp.portal.compute.spi.ManualRoutingPolicy;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 純 JUnit 5 單元測試：ComputeFaultAndRouteBL（零 Spring 容器）。
 */
class ComputeFaultAndRouteBLTest {

    @Test
    void manualSwitchRejectsSamePrimaryAndFallbackNode() {
        ComputeFaultAndRouteBL bl = new ComputeFaultAndRouteBL(
                new ISqlExecutor() {
                    @Override
                    public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                        return Collections.emptyList();
                    }
                },
                uow -> 0,
                new ManualRoutingPolicy()
        );

        ComputeRouteSwitchRequest req = new ComputeRouteSwitchRequest();
        req.setPrimaryNodeId(1L);
        req.setFallbackNodeId(1L);

        DataPipeline pipeline = DataPipeline.create().setContext(
                GlobalContext.of("admin@cornelius.io", "DEFAULT", "127.0.0.1", "ROLE_ADMIN")
        ).put(ComputeFaultAndRouteBL.KEY_OPERATION, ComputeFaultAndRouteBL.OP_MANUAL_SWITCH)
                .put(ComputeRouteSwitchRequest.class, req);

        ApiResult<ComputeFaultsResponse> res = bl.process(pipeline, "COMPUTE_SWITCH");
        assertFalse(res.isSuccess());
        assertEquals(400, res.getCode());
    }

    @Test
    void manualSwitchSubmitsUpdatesAndAuditEvent() {
        ComputeNodeDTO n1 = new ComputeNodeDTO();
        n1.setId(1L);
        n1.setNodeName("local-mac-ollama");
        n1.setIsPrimary(true);
        n1.setEnabled(true);

        ComputeNodeDTO n2 = new ComputeNodeDTO();
        n2.setId(2L);
        n2.setNodeName("cloud-primary");
        n2.setIsFallback(true);
        n2.setEnabled(true);

        ISqlExecutor exec = new ISqlExecutor() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                if (sql.contains("compute_runtime_config")) {
                    return (List<T>) Collections.singletonList("true");
                }
                if (sql.contains("compute_resource_node")) {
                    return (List<T>) Arrays.asList(n1, n2);
                }
                return Collections.emptyList();
            }
        };

        List<SqlStatement> stmts = new ArrayList<>();
        TxSubmitter tx = uow -> {
            stmts.addAll(uow.getStatements());
            return stmts.size();
        };

        ComputeRouteSwitchRequest req = new ComputeRouteSwitchRequest();
        req.setPrimaryNodeId(2L);
        req.setFallbackNodeId(1L);
        req.setReason("本地 GPU 維護");

        ComputeFaultAndRouteBL bl = new ComputeFaultAndRouteBL(exec, tx, new ManualRoutingPolicy());
        DataPipeline pipeline = DataPipeline.create().setContext(
                GlobalContext.of("admin@cornelius.io", "DEFAULT", "127.0.0.1", "ROLE_ADMIN")
        ).put(ComputeFaultAndRouteBL.KEY_OPERATION, ComputeFaultAndRouteBL.OP_MANUAL_SWITCH)
                .put(ComputeRouteSwitchRequest.class, req);

        ApiResult<ComputeFaultsResponse> res = bl.process(pipeline, "COMPUTE_SWITCH");
        assertTrue(res.isSuccess());
        assertEquals("MANUAL", res.getData().getRoutingPolicyCode());
        // reset + set primary + set fallback + insert event
        assertEquals(4, stmts.size());
    }

    @Test
    void defaultZeroAiModeReturnsNonePrimaryRouteAndSupportsMasterToggleOff() {
        ISqlExecutor exec = new ISqlExecutor() {
            @Override
            public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                return Collections.emptyList(); // ai_compute_enabled 未設 ➔ 預設 OFF
            }
        };

        List<SqlStatement> stmts = new ArrayList<>();
        TxSubmitter tx = uow -> {
            stmts.addAll(uow.getStatements());
            return stmts.size();
        };

        ComputeFaultAndRouteBL bl = new ComputeFaultAndRouteBL(exec, tx, new ManualRoutingPolicy());
        DataPipeline pipeline = DataPipeline.create().setContext(
                GlobalContext.of("admin@cornelius.io", "DEFAULT", "127.0.0.1", "ROLE_ADMIN")
        ).put(ComputeFaultAndRouteBL.KEY_OPERATION, ComputeFaultAndRouteBL.OP_TOGGLE_AI_MASTER)
                .put(ComputeFaultAndRouteBL.KEY_AI_ENABLED, Boolean.FALSE);

        ApiResult<ComputeFaultsResponse> res = bl.process(pipeline, "COMPUTE_MASTER_SWITCH");
        assertTrue(res.isSuccess());
        assertEquals(Boolean.FALSE, res.getData().getAiComputeEnabled());
        assertNull(res.getData().getPrimaryNodeId());
        assertEquals("NONE", res.getData().getPrimaryNodeName());
        // upsert config + reset is_primary=0 + insert audit event
        assertEquals(3, stmts.size());
    }
}

