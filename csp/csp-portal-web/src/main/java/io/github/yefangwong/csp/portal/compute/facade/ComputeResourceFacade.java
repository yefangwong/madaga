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

package io.github.yefangwong.csp.portal.compute.facade;

import common.api.ApiResult;
import io.github.yefangwong.csp.portal.compute.bl.*;
import io.github.yefangwong.csp.portal.compute.core.ISqlExecutor;
import io.github.yefangwong.csp.portal.compute.core.TxSubmitter;
import io.github.yefangwong.csp.portal.compute.dto.*;
import io.github.yefangwong.csp.portal.compute.spi.CommunityHttpComputeAdapter;
import io.github.yefangwong.csp.portal.compute.spi.IComputeResourceAdapter;
import io.github.yefangwong.csp.portal.compute.spi.IComputeRoutingPolicy;
import io.github.yefangwong.csp.portal.compute.spi.ManualRoutingPolicy;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * ComputeResourceFacade - AI 算力管理模組外層無狀態門面（Stateless Singleton）。
 * 負責承接 Spring 容器依賴並實例化純 Java POJO BaseBL 執行 5 大標準工序。
 */
@Service
public class ComputeResourceFacade {

    private final ISqlExecutor sqlExecutor;
    private final TxSubmitter txSubmitter;
    private final IComputeResourceAdapter computeAdapter;
    private final IComputeRoutingPolicy routingPolicy;

    public ComputeResourceFacade(ISqlExecutor sqlExecutor, TxSubmitter txSubmitter) {
        this.sqlExecutor = sqlExecutor;
        this.txSubmitter = txSubmitter;
        this.computeAdapter = new CommunityHttpComputeAdapter();
        this.routingPolicy = new ManualRoutingPolicy();
    }

    public ApiResult<ComputeInventoryResponse> listNodes(GlobalContext ctx,
                                                         String nodeType,
                                                         String status,
                                                         String keyword) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeResourceListBL.KEY_NODE_TYPE, nodeType)
                .put(ComputeResourceListBL.KEY_STATUS, status)
                .put(ComputeResourceListBL.KEY_KEYWORD, keyword);
        return new ComputeResourceListBL(sqlExecutor).process(pipeline, "COMPUTE_LIST");
    }

    public ApiResult<ComputeNodeDTO> createNode(GlobalContext ctx, ComputeNodeSaveRequest request) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeResourceSaveBL.KEY_OPERATION, ComputeResourceSaveBL.OP_CREATE)
                .put(ComputeNodeSaveRequest.class, request);
        return new ComputeResourceSaveBL(sqlExecutor, txSubmitter).process(pipeline, "COMPUTE_CREATE");
    }

    public ApiResult<ComputeNodeDTO> updateNode(GlobalContext ctx, Long id, ComputeNodeSaveRequest request) {
        if (request != null) {
            request.setId(id);
        }
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeResourceSaveBL.KEY_OPERATION, ComputeResourceSaveBL.OP_UPDATE)
                .put(ComputeNodeSaveRequest.class, request);
        return new ComputeResourceSaveBL(sqlExecutor, txSubmitter).process(pipeline, "COMPUTE_UPDATE");
    }

    public ApiResult<ComputeNodeDTO> toggleEnabled(GlobalContext ctx, Long id, Boolean enabled) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeResourceSaveBL.KEY_OPERATION, ComputeResourceSaveBL.OP_TOGGLE_ENABLE)
                .put(ComputeResourceSaveBL.KEY_NODE_ID, id)
                .put(ComputeResourceSaveBL.KEY_ENABLED, enabled);
        return new ComputeResourceSaveBL(sqlExecutor, txSubmitter).process(pipeline, "COMPUTE_TOGGLE");
    }

    public ApiResult<ComputeNodeDTO> deleteNode(GlobalContext ctx, Long id) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeResourceSaveBL.KEY_OPERATION, ComputeResourceSaveBL.OP_DELETE)
                .put(ComputeResourceSaveBL.KEY_NODE_ID, id);
        return new ComputeResourceSaveBL(sqlExecutor, txSubmitter).process(pipeline, "COMPUTE_DELETE");
    }

    public ApiResult<List<ComputeProbeResultDTO>> probeNodes(GlobalContext ctx, Long nodeId) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx);
        if (nodeId != null) {
            pipeline.put(ComputeHealthProbeBL.KEY_NODE_ID, nodeId);
        }
        return new ComputeHealthProbeBL(sqlExecutor, txSubmitter, computeAdapter)
                .process(pipeline, nodeId != null ? "COMPUTE_PROBE_ONE" : "COMPUTE_PROBE_ALL");
    }

    public ApiResult<ComputeQosSummaryDTO> getQosSummary(GlobalContext ctx, String timeRange) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeQosSummaryBL.KEY_TIME_RANGE, timeRange);
        return new ComputeQosSummaryBL(sqlExecutor).process(pipeline, "COMPUTE_QOS");
    }

    public ApiResult<ComputeFaultsResponse> getFaultsAndRouting(GlobalContext ctx) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeFaultAndRouteBL.KEY_OPERATION, ComputeFaultAndRouteBL.OP_QUERY);
        return new ComputeFaultAndRouteBL(sqlExecutor, txSubmitter, routingPolicy)
                .process(pipeline, "COMPUTE_FAULTS");
    }

    public ApiResult<ComputeFaultsResponse> manualSwitchRoute(GlobalContext ctx, ComputeRouteSwitchRequest request) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeFaultAndRouteBL.KEY_OPERATION, ComputeFaultAndRouteBL.OP_MANUAL_SWITCH)
                .put(ComputeRouteSwitchRequest.class, request);
        return new ComputeFaultAndRouteBL(sqlExecutor, txSubmitter, routingPolicy)
                .process(pipeline, "COMPUTE_MANUAL_SWITCH");
    }

    public ApiResult<ComputeFaultsResponse> toggleAiMasterSwitch(GlobalContext ctx, Boolean aiEnabled) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeFaultAndRouteBL.KEY_OPERATION, ComputeFaultAndRouteBL.OP_TOGGLE_AI_MASTER)
                .put(ComputeFaultAndRouteBL.KEY_AI_ENABLED, aiEnabled);
        return new ComputeFaultAndRouteBL(sqlExecutor, txSubmitter, routingPolicy)
                .process(pipeline, "COMPUTE_MASTER_SWITCH");
    }

    /**
     * 供 NLP2SQLCompiler 與語意工作台查詢目前是否已手動開啟 AI 算力（預設為 false）。
     */
    public Boolean isAiComputeEnabled() {
        return ComputeNodeRowMapper.readAiMasterEnabled(sqlExecutor);
    }

    public ApiResult<ComputeUsageSummaryDTO> getUsageSummary(GlobalContext ctx, String billingPeriod) {
        DataPipeline pipeline = DataPipeline.create().setContext(ctx)
                .put(ComputeUsageSummaryBL.KEY_BILLING_PERIOD, billingPeriod);
        return new ComputeUsageSummaryBL(sqlExecutor).process(pipeline, "COMPUTE_USAGE");
    }
}

