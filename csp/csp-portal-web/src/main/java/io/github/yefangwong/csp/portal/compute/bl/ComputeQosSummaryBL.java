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
import io.github.yefangwong.csp.portal.compute.dto.ComputeQosSummaryDTO;
import net.yefangwong.csp.common.bl.BaseBL;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;

import java.util.ArrayList;
import java.util.List;

/**
 * ComputeQosSummaryBL - 即時效能與 QoS 監控摘要 BL（Community 24h 版，100% 純 Java POJO）。
 */
public class ComputeQosSummaryBL extends BaseBL<ComputeQosSummaryDTO> {

    public static final String KEY_TIME_RANGE = "timeRange";

    private static final String SUMMARY_SQL =
            "SELECT AVG(latency_ms) AS avg_ttft, AVG(tokens_per_sec) AS avg_tps, " +
            "COUNT(*) AS total_cnt, SUM(CASE WHEN success = 1 THEN 1 ELSE 0 END) AS ok_cnt " +
            "FROM compute_usage_record";

    private static final String MODULE_SQL =
            "SELECT feature_name, AVG(latency_ms) AS avg_lat, COUNT(*) AS req_cnt, " +
            "SUM(CASE WHEN success = 1 THEN 1 ELSE 0 END) AS ok_cnt " +
            "FROM compute_usage_record GROUP BY feature_name ORDER BY req_cnt DESC";

    private static final String TREND_SQL =
            "SELECT time_slot, " +
            "AVG(CASE WHEN node_type = 'ON_PREM' THEN latency_ms END) AS local_ms, " +
            "AVG(CASE WHEN node_type <> 'ON_PREM' THEN latency_ms END) AS cloud_ms " +
            "FROM compute_usage_record GROUP BY time_slot ORDER BY time_slot ASC";

    private final ISqlExecutor sqlExecutor;

    public ComputeQosSummaryBL(ISqlExecutor sqlExecutor) {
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
            errors.add("COMPUTE_FORBIDDEN", "僅限系統管理員存取 QoS 監控資料");
            return false;
        }
        return true;
    }

    @Override
    protected ComputeQosSummaryDTO executeBusiness(DataPipeline pipeline) {
        String timeRange = pipeline.get(KEY_TIME_RANGE, String.class);
        if (timeRange == null || timeRange.trim().isEmpty()) {
            timeRange = "24H";
        }

        ComputeQosSummaryDTO dto = new ComputeQosSummaryDTO();
        dto.setTimeRange(timeRange);

        List<double[]> summaryRows = sqlExecutor.query(SUMMARY_SQL, rs -> new double[]{
                rs.getDouble("avg_ttft"),
                rs.getDouble("avg_tps"),
                rs.getDouble("total_cnt"),
                rs.getDouble("ok_cnt")
        });

        if (!summaryRows.isEmpty() && summaryRows.get(0)[2] > 0) {
            double[] s = summaryRows.get(0);
            dto.setAvgTtftMs((int) Math.round(s[0]));
            dto.setAvgTokensPerSec(Math.round(s[1] * 10.0) / 10.0);
            double rate = (s[3] / s[2]) * 100.0;
            dto.setSuccessRatePct(Math.round(rate * 10.0) / 10.0);
        } else {
            dto.setAvgTtftMs(0);
            dto.setAvgTokensPerSec(0.0);
            dto.setSuccessRatePct(100.0);
        }

        List<ComputeQosSummaryDTO.TrendPoint> trendPoints = sqlExecutor.query(TREND_SQL, rs -> {
            String slot = rs.getString("time_slot");
            int localMs = (int) Math.round(rs.getDouble("local_ms"));
            int cloudMs = (int) Math.round(rs.getDouble("cloud_ms"));
            return new ComputeQosSummaryDTO.TrendPoint(slot, localMs, cloudMs);
        });
        dto.setTrendPoints(trendPoints != null ? trendPoints : new ArrayList<>());

        List<ComputeQosSummaryDTO.ModuleLatency> moduleLatencies = sqlExecutor.query(MODULE_SQL, rs -> {
            String feature = rs.getString("feature_name");
            int avgLat = (int) Math.round(rs.getDouble("avg_lat"));
            int reqCnt = rs.getInt("req_cnt");
            int okCnt = rs.getInt("ok_cnt");
            double pct = reqCnt > 0 ? Math.round(((double) okCnt / reqCnt) * 1000.0) / 10.0 : 100.0;
            return new ComputeQosSummaryDTO.ModuleLatency(feature, avgLat, pct, reqCnt);
        });
        dto.setModuleLatencies(moduleLatencies != null ? moduleLatencies : new ArrayList<>());
        return dto;
    }
}

