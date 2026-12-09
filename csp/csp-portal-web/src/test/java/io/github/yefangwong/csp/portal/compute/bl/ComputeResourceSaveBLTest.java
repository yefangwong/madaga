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
import io.github.yefangwong.csp.portal.compute.core.UnitOfWork;
import io.github.yefangwong.csp.portal.compute.dto.ComputeInventoryResponse;
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;
import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeSaveRequest;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 純 JUnit 5 單元測試：ComputeResourceSaveBL 與 ComputeResourceListBL（零 Spring 容器）。
 */
class ComputeResourceSaveBLTest {

    private static GlobalContext adminCtx() {
        return GlobalContext.of("admin@cornelius.io", "DEFAULT", "127.0.0.1", "ROLE_ADMIN");
    }

    private static GlobalContext userCtx() {
        return GlobalContext.of("guest@cornelius.io", "DEFAULT", "127.0.0.1", "USER");
    }

    @Test
    void createNodeEncryptsApiKeyAndSubmitsUnitOfWork() {
        List<SqlStatement> captured = new ArrayList<>();
        TxSubmitter tx = uow -> {
            captured.addAll(uow.getStatements());
            return 1;
        };
        ISqlExecutor exec = new ISqlExecutor() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                ComputeNodeDTO node = new ComputeNodeDTO();
                node.setId(10L);
                node.setNodeName("local-mac-ollama");
                node.setNodeType("ON_PREM");
                node.setProviderType("OLLAMA");
                node.setEndpointUrl("http://127.0.0.1:11434");
                node.setModelName("qwen2.5:7b");
                node.setStatus("OK");
                node.setEnabled(true);
                node.setHasApiKey(true);
                return (List<T>) Collections.singletonList(node);
            }
        };

        ComputeNodeSaveRequest req = new ComputeNodeSaveRequest();
        req.setNodeName("local-mac-ollama");
        req.setNodeType("ON_PREM");
        req.setProviderType("OLLAMA");
        req.setEndpointUrl("http://127.0.0.1:11434");
        req.setModelName("qwen2.5:7b");
        req.setApiKey("sk-secret-token-1234");
        req.setEnabled(true);

        DataPipeline pipeline = DataPipeline.create().setContext(adminCtx())
                .put(ComputeResourceSaveBL.KEY_OPERATION, ComputeResourceSaveBL.OP_CREATE)
                .put(ComputeNodeSaveRequest.class, req);

        ComputeResourceSaveBL bl = new ComputeResourceSaveBL(exec, tx);
        ApiResult<ComputeNodeDTO> result = bl.process(pipeline, "COMPUTE_CREATE");

        assertTrue(result.isSuccess());
        assertNotNull(result.getData());
        assertEquals("local-mac-ollama", result.getData().getNodeName());
        assertEquals(1, captured.size());
        // 確認寫入 DB 的 API Key 已加密，絕非明文
        Object persistedKey = captured.get(0).getParameters().get(5);
        assertNotEquals("sk-secret-token-1234", persistedKey);
    }

    @Test
    void createNodeRejectsInvalidEndpointUrl() {
        ComputeResourceSaveBL bl = new ComputeResourceSaveBL(
                new ISqlExecutor() {
                    @Override
                    public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                        return Collections.emptyList();
                    }
                },
                uow -> 0
        );

        ComputeNodeSaveRequest req = new ComputeNodeSaveRequest();
        req.setNodeName("bad-node");
        req.setNodeType("CLOUD");
        req.setProviderType("OPENAI_COMPATIBLE");
        req.setEndpointUrl("ftp://invalid-endpoint");
        req.setModelName("gpt-4o-mini");

        DataPipeline pipeline = DataPipeline.create().setContext(adminCtx())
                .put(ComputeResourceSaveBL.KEY_OPERATION, ComputeResourceSaveBL.OP_CREATE)
                .put(ComputeNodeSaveRequest.class, req);

        ApiResult<ComputeNodeDTO> result = bl.process(pipeline, "COMPUTE_CREATE");
        assertFalse(result.isSuccess());
        assertEquals(400, result.getCode());
    }

    @Test
    void nonAdminIsRejectedWith403() {
        ComputeResourceSaveBL bl = new ComputeResourceSaveBL(
                new ISqlExecutor() {
                    @Override
                    public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                        return Collections.emptyList();
                    }
                },
                uow -> 0
        );

        DataPipeline pipeline = DataPipeline.create().setContext(userCtx())
                .put(ComputeResourceSaveBL.KEY_OPERATION, ComputeResourceSaveBL.OP_DELETE)
                .put(ComputeResourceSaveBL.KEY_NODE_ID, 1L);

        ApiResult<ComputeNodeDTO> result = bl.process(pipeline, "COMPUTE_DELETE");
        assertFalse(result.isSuccess());
        assertEquals(403, result.getCode());
    }

    @Test
    void listComputesKpiCountsAndAppliesFilters() {
        ComputeNodeDTO n1 = new ComputeNodeDTO();
        n1.setId(1L);
        n1.setNodeName("local-mac-ollama");
        n1.setNodeType("ON_PREM");
        n1.setModelName("qwen2.5:7b");
        n1.setStatus("OK");
        n1.setEnabled(true);

        ComputeNodeDTO n2 = new ComputeNodeDTO();
        n2.setId(2L);
        n2.setNodeName("gpu-lab-node-02");
        n2.setNodeType("EDGE");
        n2.setModelName("llama3.1:8b");
        n2.setStatus("CIRCUIT_OPEN");
        n2.setEnabled(true);

        ISqlExecutor exec = new ISqlExecutor() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                if (sql.contains("compute_runtime_config")) {
                    return Collections.emptyList();
                }
                List<ComputeNodeDTO> list = new ArrayList<>();
                list.add(n1);
                list.add(n2);
                return (List<T>) list;
            }
        };

        DataPipeline pipeline = DataPipeline.create().setContext(adminCtx())
                .put(ComputeResourceListBL.KEY_NODE_TYPE, "ON_PREM");

        ComputeResourceListBL bl = new ComputeResourceListBL(exec);
        ApiResult<ComputeInventoryResponse> res = bl.process(pipeline, "COMPUTE_LIST");

        assertTrue(res.isSuccess());
        assertEquals(Boolean.FALSE, res.getData().getAiComputeEnabled());
        assertEquals(2, res.getData().getTotalCount());
        assertEquals(1, res.getData().getHealthyCount());
        assertEquals(1, res.getData().getCircuitOpenCount());
        assertEquals(1, res.getData().getNodes().size());
        assertEquals("local-mac-ollama", res.getData().getNodes().get(0).getNodeName());
    }
}

