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
 * Human-in-the-Loop 確認或編輯後執行 SQL 請求 DTO。
 */
public class SemanticExecuteRequest {

    private String sql;
    private List<String> allowedTables;
    private Boolean humanEdited;

    public String getSql() {
        return sql;
    }

    public void setSql(String sql) {
        this.sql = sql;
    }

    public List<String> getAllowedTables() {
        return allowedTables;
    }

    public void setAllowedTables(List<String> allowedTables) {
        this.allowedTables = allowedTables;
    }

    public Boolean getHumanEdited() {
        return humanEdited;
    }

    public void setHumanEdited(Boolean humanEdited) {
        this.humanEdited = humanEdited;
    }
}

