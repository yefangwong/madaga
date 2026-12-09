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
 * 零 ERD 外流安全推理與真實查詢結果回應 DTO。
 */
public class SemanticInferResponse {

    private String cloudPayloadJson;
    private String abstractSql;
    private String rehydratedSql;
    private List<String> guardChecks;
    private List<String> columns;
    private List<List<String>> rows;
    private Integer rowCount;
    private Long executionTimeMs;

    public String getCloudPayloadJson() {
        return cloudPayloadJson;
    }

    public void setCloudPayloadJson(String cloudPayloadJson) {
        this.cloudPayloadJson = cloudPayloadJson;
    }

    public String getAbstractSql() {
        return abstractSql;
    }

    public void setAbstractSql(String abstractSql) {
        this.abstractSql = abstractSql;
    }

    public String getRehydratedSql() {
        return rehydratedSql;
    }

    public void setRehydratedSql(String rehydratedSql) {
        this.rehydratedSql = rehydratedSql;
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

