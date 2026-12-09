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
import io.github.yefangwong.csp.portal.compute.dto.ComputeUsageSummaryDTO;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 純 JUnit 5 單元測試：ComputeUsageSummaryBL（零 Spring 容器）。
 */
class ComputeUsageSummaryBLTest {

    @Test
    void aggregatesTokensAndBudgetPercentage() {
        ComputeUsageSummaryDTO.UsageBreakdownRow r1 = new ComputeUsageSummaryDTO.UsageBreakdownRow();
        r1.setNodeName("local-mac-ollama");
        r1.setFeatureName("語意萃取 (Ontology)");
        r1.setInputTokens(950000L);
        r1.setOutputTokens(120000L);
        r1.setEstimatedCostUsd(0.0);

        ComputeUsageSummaryDTO.UsageBreakdownRow r2 = new ComputeUsageSummaryDTO.UsageBreakdownRow();
        r2.setNodeName("cloud-primary");
        r2.setFeatureName("智慧報表 (Text-to-SQL)");
        r2.setInputTokens(450000L);
        r2.setOutputTokens(160000L);
        r2.setEstimatedCostUsd(4.20);

        ISqlExecutor exec = new ISqlExecutor() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                return (List<T>) Arrays.asList(r1, r2);
            }
        };

        ComputeUsageSummaryBL bl = new ComputeUsageSummaryBL(exec);
        DataPipeline pipeline = DataPipeline.create().setContext(
                GlobalContext.of("admin@cornelius.io", "DEFAULT", "127.0.0.1", "ROLE_ADMIN")
        ).put(ComputeUsageSummaryBL.KEY_BILLING_PERIOD, "2026-12");

        ApiResult<ComputeUsageSummaryDTO> res = bl.process(pipeline, "COMPUTE_USAGE");
        assertTrue(res.isSuccess());
        assertEquals(1400000L, res.getData().getTotalInputTokens());
        assertEquals(280000L, res.getData().getTotalOutputTokens());
        assertEquals(4.20, res.getData().getEstimatedCostUsd());
        assertEquals(21.0, res.getData().getBudgetUsedPct());
    }
}

