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

package io.github.yefangwong.csp.portal.compute.dto;

import java.util.List;

/**
 * 用量統計與單專案配額水位回應 DTO（Community 版）。
 */
public class ComputeUsageSummaryDTO {

    private String billingPeriod;
    private Long totalInputTokens;
    private Long totalOutputTokens;
    private Double estimatedCostUsd;
    private Double monthlyBudgetUsd;
    private Double budgetUsedPct;
    private List<UsageBreakdownRow> rows;

    public static class UsageBreakdownRow {
        private String nodeName;
        private String featureName;
        private Long inputTokens;
        private Long outputTokens;
        private Double estimatedCostUsd;

        public String getNodeName() {
            return nodeName;
        }

        public void setNodeName(String nodeName) {
            this.nodeName = nodeName;
        }

        public String getFeatureName() {
            return featureName;
        }

        public void setFeatureName(String featureName) {
            this.featureName = featureName;
        }

        public Long getInputTokens() {
            return inputTokens;
        }

        public void setInputTokens(Long inputTokens) {
            this.inputTokens = inputTokens;
        }

        public Long getOutputTokens() {
            return outputTokens;
        }

        public void setOutputTokens(Long outputTokens) {
            this.outputTokens = outputTokens;
        }

        public Double getEstimatedCostUsd() {
            return estimatedCostUsd;
        }

        public void setEstimatedCostUsd(Double estimatedCostUsd) {
            this.estimatedCostUsd = estimatedCostUsd;
        }
    }

    public String getBillingPeriod() {
        return billingPeriod;
    }

    public void setBillingPeriod(String billingPeriod) {
        this.billingPeriod = billingPeriod;
    }

    public Long getTotalInputTokens() {
        return totalInputTokens;
    }

    public void setTotalInputTokens(Long totalInputTokens) {
        this.totalInputTokens = totalInputTokens;
    }

    public Long getTotalOutputTokens() {
        return totalOutputTokens;
    }

    public void setTotalOutputTokens(Long totalOutputTokens) {
        this.totalOutputTokens = totalOutputTokens;
    }

    public Double getEstimatedCostUsd() {
        return estimatedCostUsd;
    }

    public void setEstimatedCostUsd(Double estimatedCostUsd) {
        this.estimatedCostUsd = estimatedCostUsd;
    }

    public Double getMonthlyBudgetUsd() {
        return monthlyBudgetUsd;
    }

    public void setMonthlyBudgetUsd(Double monthlyBudgetUsd) {
        this.monthlyBudgetUsd = monthlyBudgetUsd;
    }

    public Double getBudgetUsedPct() {
        return budgetUsedPct;
    }

    public void setBudgetUsedPct(Double budgetUsedPct) {
        this.budgetUsedPct = budgetUsedPct;
    }

    public List<UsageBreakdownRow> getRows() {
        return rows;
    }

    public void setRows(List<UsageBreakdownRow> rows) {
        this.rows = rows;
    }
}

