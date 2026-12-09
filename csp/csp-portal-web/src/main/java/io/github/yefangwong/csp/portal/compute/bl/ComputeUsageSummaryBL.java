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
import io.github.yefangwong.csp.portal.compute.dto.ComputeUsageSummaryDTO;
import net.yefangwong.csp.common.bl.BaseBL;
import net.yefangwong.csp.common.context.DataPipeline;
import net.yefangwong.csp.common.context.GlobalContext;

import java.time.YearMonth;
import java.util.List;

/**
 * ComputeUsageSummaryBL - 單專案／個人 Token 用量與預算水位統計 BL（Community 版，100% 純 Java POJO）。
 */
public class ComputeUsageSummaryBL extends BaseBL<ComputeUsageSummaryDTO> {

    public static final String KEY_BILLING_PERIOD = "billingPeriod";
    public static final double DEFAULT_MONTHLY_BUDGET_USD = 20.0;

    private static final String USAGE_BREAKDOWN_SQL =
            "SELECT node_name, feature_name, " +
            "SUM(input_tokens) AS in_tok, SUM(output_tokens) AS out_tok, " +
            "SUM(estimated_cost_usd) AS cost_usd " +
            "FROM compute_usage_record WHERE billing_period = ? " +
            "GROUP BY node_name, feature_name ORDER BY cost_usd DESC, in_tok DESC";

    private final ISqlExecutor sqlExecutor;

    public ComputeUsageSummaryBL(ISqlExecutor sqlExecutor) {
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
            errors.add("COMPUTE_FORBIDDEN", "僅限系統管理員存取用量統計");
            return false;
        }
        return true;
    }

    @Override
    protected ComputeUsageSummaryDTO executeBusiness(DataPipeline pipeline) {
        String period = pipeline.get(KEY_BILLING_PERIOD, String.class);
        if (period == null || period.trim().isEmpty()) {
            period = YearMonth.now().toString();
        }

        List<ComputeUsageSummaryDTO.UsageBreakdownRow> rows = sqlExecutor.query(
                USAGE_BREAKDOWN_SQL,
                rs -> {
                    ComputeUsageSummaryDTO.UsageBreakdownRow row = new ComputeUsageSummaryDTO.UsageBreakdownRow();
                    row.setNodeName(rs.getString("node_name"));
                    row.setFeatureName(rs.getString("feature_name"));
                    row.setInputTokens(rs.getLong("in_tok"));
                    row.setOutputTokens(rs.getLong("out_tok"));
                    row.setEstimatedCostUsd(Math.round(rs.getDouble("cost_usd") * 100.0) / 100.0);
                    return row;
                },
                period
        );

        long totalIn = 0L;
        long totalOut = 0L;
        double totalCost = 0.0;
        for (ComputeUsageSummaryDTO.UsageBreakdownRow row : rows) {
            totalIn += row.getInputTokens() != null ? row.getInputTokens() : 0L;
            totalOut += row.getOutputTokens() != null ? row.getOutputTokens() : 0L;
            totalCost += row.getEstimatedCostUsd() != null ? row.getEstimatedCostUsd() : 0.0;
        }

        double roundedCost = Math.round(totalCost * 100.0) / 100.0;
        double budgetPct = Math.round((roundedCost / DEFAULT_MONTHLY_BUDGET_USD) * 1000.0) / 10.0;

        ComputeUsageSummaryDTO dto = new ComputeUsageSummaryDTO();
        dto.setBillingPeriod(period);
        dto.setTotalInputTokens(totalIn);
        dto.setTotalOutputTokens(totalOut);
        dto.setEstimatedCostUsd(roundedCost);
        dto.setMonthlyBudgetUsd(DEFAULT_MONTHLY_BUDGET_USD);
        dto.setBudgetUsedPct(budgetPct);
        dto.setRows(rows);
        return dto;
    }
}

