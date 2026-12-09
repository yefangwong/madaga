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

package io.github.yefangwong.csp.portal.dto.semantic;

import java.util.List;

/**
 * Human-in-the-Loop 執行查詢結果回應 DTO。
 */
public class SemanticExecuteResponse {

    private String executedSql;
    private Boolean humanEdited;
    private List<String> guardChecks;
    private List<String> columns;
    private List<List<String>> rows;
    private Integer rowCount;
    private Long executionTimeMs;

    public String getExecutedSql() {
        return executedSql;
    }

    public void setExecutedSql(String executedSql) {
        this.executedSql = executedSql;
    }

    public Boolean getHumanEdited() {
        return humanEdited;
    }

    public void setHumanEdited(Boolean humanEdited) {
        this.humanEdited = humanEdited;
    }

    public List<String> getGuardChecks() {
        return guardChecks;
    }

    public void setGuardChecks(List<String> guardChecks) {
        this.guardChecks = guardChecks;
    }

    public List<String> getColumns() {
        return columns;
    }

    public void setColumns(List<String> columns) {
        this.columns = columns;
    }

    public List<List<String>> getRows() {
        return rows;
    }

    public void setRows(List<List<String>> rows) {
        this.rows = rows;
    }

    public Integer getRowCount() {
        return rowCount;
    }

    public void setRowCount(Integer rowCount) {
        this.rowCount = rowCount;
    }

    public Long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public void setExecutionTimeMs(Long executionTimeMs) {
        this.executionTimeMs = executionTimeMs;
    }
}

