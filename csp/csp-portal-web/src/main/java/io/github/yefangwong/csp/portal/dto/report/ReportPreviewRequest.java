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

package io.github.yefangwong.csp.portal.dto.report;

import java.util.List;

/**
 * 智慧報表產生器預覽查詢請求 DTO（純結構化 AST，零手寫 SQL）。
 */
public class ReportPreviewRequest {

    private List<String> tables;
    private List<String> columns;
    private List<ReportFilterCondition> filters;
    private List<String> groupBy;
    private List<ReportMetricSpec> metrics;
    private List<ReportSortSpec> sorts;
    private Integer limit;

    public List<String> getTables() {
        return tables;
    }

    public void setTables(List<String> tables) {
        this.tables = tables;
    }

    public List<String> getColumns() {
        return columns;
    }

    public void setColumns(List<String> columns) {
        this.columns = columns;
    }

    public List<ReportFilterCondition> getFilters() {
        return filters;
    }

    public void setFilters(List<ReportFilterCondition> filters) {
        this.filters = filters;
    }

    public List<String> getGroupBy() {
        return groupBy;
    }

    public void setGroupBy(List<String> groupBy) {
        this.groupBy = groupBy;
    }

    public List<ReportMetricSpec> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<ReportMetricSpec> metrics) {
        this.metrics = metrics;
    }

    public List<ReportSortSpec> getSorts() {
        return sorts;
    }

    public void setSorts(List<ReportSortSpec> sorts) {
        this.sorts = sorts;
    }

    public Integer getLimit() {
        return limit;
    }

    public void setLimit(Integer limit) {
        this.limit = limit;
    }
}

