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
import io.github.yefangwong.csp.portal.compute.dto.ComputeQosSummaryDTO;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 純 JUnit 5 單元測試：ComputeQosSummaryBL（零 Spring 容器）。
 */
class ComputeQosSummaryBLTest {

    @Test
    void computesQosMetricsCorrectly() {
        ISqlExecutor exec = new ISqlExecutor() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
                if (sql.contains("AVG(latency_ms) AS avg_ttft")) {
                    return (List<T>) Collections.singletonList(new double[]{215.4, 48.62, 100.0, 99.0});
                }
                if (sql.contains("GROUP BY time_slot")) {
                    return (List<T>) Collections.singletonList(
                            new ComputeQosSummaryDTO.TrendPoint("10:00", 120, 460));
                }
                return (List<T>) Collections.singletonList(
                        new ComputeQosSummaryDTO.ModuleLatency("SQL 語意推理", 310, 99.2, 65));
            }
        };

        ComputeQosSummaryBL bl = new ComputeQosSummaryBL(exec);
        DataPipeline pipeline = DataPipeline.create().setContext(
                GlobalContext.of("admin@cornelius.io", "DEFAULT", "127.0.0.1", "ROLE_ADMIN")
        ).put(ComputeQosSummaryBL.KEY_TIME_RANGE, "24H");

        ApiResult<ComputeQosSummaryDTO> result = bl.process(pipeline, "COMPUTE_QOS");
        assertTrue(result.isSuccess());
        assertEquals(215, result.getData().getAvgTtftMs());
        assertEquals(48.6, result.getData().getAvgTokensPerSec());
        assertEquals(99.0, result.getData().getSuccessRatePct());
        assertEquals(1, result.getData().getTrendPoints().size());
        assertEquals(1, result.getData().getModuleLatencies().size());
    }
}

