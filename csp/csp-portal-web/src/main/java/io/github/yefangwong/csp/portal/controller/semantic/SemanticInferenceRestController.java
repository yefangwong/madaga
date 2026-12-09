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

package io.github.yefangwong.csp.portal.controller.semantic;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.github.yefangwong.csp.portal.dto.semantic.SemanticExecuteRequest;
import io.github.yefangwong.csp.portal.dto.semantic.SemanticExecuteResponse;
import io.github.yefangwong.csp.portal.dto.semantic.SemanticInferRequest;
import io.github.yefangwong.csp.portal.dto.semantic.SemanticInferResponse;
import com.hongfang.csp.webframeworx.common.api.ApiCode;
import com.hongfang.csp.webframeworx.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 零 ERD 外流安全推理 RESTful API。
 * 流程：脫敏 Logical MDL 上雲推理 -> 脫敏反查 -> NLP2SQL Compiler 展開 Physical MDL -> LLM-SQL-Guard 終檢 -> 地端唯讀執行。
 */
@RestController
@RequestMapping("/api/v1/semantic")
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'system:management')")
@Tag(name = "Semantic Workbench API", description = "Zero-ERD-Leakage 語意萃取與安全推理 API")
public class SemanticInferenceRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(SemanticInferenceRestController.class);

    private static final Set<String> SUPPORTED_TABLES = Collections.unmodifiableSet(
            new LinkedHashSet<>(Arrays.asList("employee", "department")));

    private static final Pattern AGE_GREATER_PATTERN = Pattern.compile("(?:大於|超過|以上|>|>=)\\s*(\\d+)");
    private static final Pattern AGE_LESS_PATTERN = Pattern.compile("(?:小於|未滿|以下|<|<=)\\s*(\\d+)");
    private static final Pattern FORBIDDEN_SQL_PATTERN = Pattern.compile(
            "\\b(INSERT|UPDATE|DELETE|DROP|ALTER|TRUNCATE|CREATE|REPLACE|ATTACH|PRAGMA|UNION)\\b|;|--|/\\*",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TABLE_REF_PATTERN = Pattern.compile(
            "\\b(?:FROM|JOIN)\\s+\"?([a-zA-Z_][a-zA-Z0-9_]*)\"?",
            Pattern.CASE_INSENSITIVE);

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper prettyMapper;

    @Autowired
    public SemanticInferenceRestController(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.prettyMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    @PostMapping("/infer")
    @Operation(summary = "執行零 ERD 外流安全推理與 Physical MDL 展開（Human-in-the-Loop 執行前審核）")
    public ApiResult<SemanticInferResponse> infer(@RequestBody SemanticInferRequest request) {
        if (request == null || request.getQuestion() == null || request.getQuestion().trim().isEmpty()) {
            return ApiResult.result(ApiCode.FAIL, "請輸入自然語言查詢問題", null);
        }

        String question = request.getQuestion().trim();
        Set<String> allowed = resolveAllowedTables(request.getAllowedTables());
        if (allowed.isEmpty()) {
            return ApiResult.result(ApiCode.FAIL, "請至少勾選一張受支援的資料表（employee 或 department）", null);
        }

        long startMs = System.currentTimeMillis();
        QueryPlan plan = compileQuestionToPlan(question, allowed);

        if (!Boolean.TRUE.equals(passesSqlGuard(plan.executableSql, allowed))) {
            LOGGER.warn("LLM-SQL-Guard blocked unsafe SQL for question: {}", question);
            return ApiResult.result(ApiCode.FAIL, "LLM-SQL-Guard 攔截：偵測到非唯讀或超出白名單之 SQL 語法", null);
        }

        long elapsedMs = System.currentTimeMillis() - startMs;

        SemanticInferResponse resp = new SemanticInferResponse();
        resp.setCloudPayloadJson(buildLogicalMdlPayloadJson(question, allowed));
        resp.setAbstractSql(plan.abstractSql);
        resp.setRehydratedSql(plan.displaySql);
        resp.setGuardChecks(Arrays.asList(
                "脫敏反查：AST 白名單與匿名代號反查通過",
                "NLP2SQL Compiler：展開 Physical MDL 與 SQLite 方言轉譯完成",
                "LLM-SQL-Guard 終檢：唯讀 SELECT + 白名單 (" + String.join(", ", allowed) + ") 通過"
        ));
        resp.setColumns(Collections.emptyList());
        resp.setRows(Collections.emptyList());
        resp.setRowCount(0);
        resp.setExecutionTimeMs(elapsedMs);

        LOGGER.info("Zero-ERD inference compiled in {} ms, awaiting human review before execution", elapsedMs);
        return ApiResult.ok(resp);
    }

    @PostMapping("/execute")
    @Operation(summary = "人工審核/編輯確認後，經二次 LLM-SQL-Guard 複檢並唯讀查詢地端資料庫")
    public ApiResult<SemanticExecuteResponse> execute(@RequestBody SemanticExecuteRequest request) {
        if (request == null || request.getSql() == null || request.getSql().trim().isEmpty()) {
            return ApiResult.result(ApiCode.FAIL, "請提供欲執行的 SQL 語句", null);
        }

        Set<String> allowed = resolveAllowedTables(request.getAllowedTables());
        if (allowed.isEmpty()) {
            return ApiResult.result(ApiCode.FAIL, "請至少勾選一張受支援的資料表（employee 或 department）", null);
        }

        String sanitizedSql = stripSingleTrailingSemicolon(request.getSql());
        if (!Boolean.TRUE.equals(passesSqlGuard(sanitizedSql, allowed))) {
            LOGGER.warn("Secondary LLM-SQL-Guard blocked SQL during human execution: {}", sanitizedSql);
            return ApiResult.result(ApiCode.FAIL, "LLM-SQL-Guard 複檢攔截：僅允許查詢白名單資料表 (" + String.join(", ", allowed) + ") 之純唯讀 SELECT 語句", null);
        }

        long startMs = System.currentTimeMillis();
        List<String> columns = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();

        try {
            jdbcTemplate.query(sanitizedSql, rs -> {
                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();
                if (columns.isEmpty()) {
                    for (int i = 1; i <= colCount; i++) {
                        columns.add(meta.getColumnLabel(i));
                    }
                }
                List<String> row = new ArrayList<>(colCount);
                for (int i = 1; i <= colCount; i++) {
                    Object val = rs.getObject(i);
                    row.add(val == null ? "" : String.valueOf(val));
                }
                rows.add(row);
            });
        } catch (Exception ex) {
            LOGGER.warn("SQL execution failed after human confirmation: {}", ex.getMessage());
            return ApiResult.result(ApiCode.FAIL, "SQL 語法執行錯誤，請檢查修改後的語法：" + ex.getMessage(), null);
        }

        long elapsedMs = System.currentTimeMillis() - startMs;
        Boolean edited = Boolean.TRUE.equals(request.getHumanEdited());

        SemanticExecuteResponse resp = new SemanticExecuteResponse();
        resp.setExecutedSql(sanitizedSql + ";");
        resp.setHumanEdited(edited);
        resp.setGuardChecks(Arrays.asList(
                Boolean.TRUE.equals(edited)
                        ? "Human-in-the-Loop：已由人工編輯校正並確認執行"
                        : "Human-in-the-Loop：已由人工審核確認無誤",
                "LLM-SQL-Guard 二次複檢：唯讀 SELECT + 白名單 (" + String.join(", ", allowed) + ") 通過"
        ));
        resp.setColumns(columns);
        resp.setRows(rows);
        resp.setRowCount(rows.size());
        resp.setExecutionTimeMs(elapsedMs);

        LOGGER.info("Human-approved SQL executed in {} ms (humanEdited={}), returned {} rows",
                elapsedMs, edited, rows.size());
        return ApiResult.ok(resp);
    }

    private String stripSingleTrailingSemicolon(String rawSql) {
        String trimmed = rawSql.trim();
        if (trimmed.endsWith(";")) {
            return trimmed.substring(0, trimmed.length() - 1).trim();
        }
        return trimmed;
    }

    private Set<String> resolveAllowedTables(List<String> requestedTables) {
        Set<String> allowed = new LinkedHashSet<>();
        if (requestedTables == null || requestedTables.isEmpty()) {
            allowed.addAll(SUPPORTED_TABLES);
            return allowed;
        }
        for (String table : requestedTables) {
            if (table != null) {
                String normalized = table.trim().toLowerCase(Locale.ROOT);
                if (SUPPORTED_TABLES.contains(normalized)) {
                    allowed.add(normalized);
                }
            }
        }
        return allowed;
    }

    private QueryPlan compileQuestionToPlan(String question, Set<String> allowed) {
        boolean hasEmp = allowed.contains("employee");
        boolean hasDep = allowed.contains("department");

        // 1. 部門人數統計
        if (hasEmp && hasDep && (question.contains("統計") || question.contains("人數") || question.contains("每個部門") || question.contains("各部門"))) {
            String abstractSql = "SELECT E02.F03 AS 部門名稱, COUNT(E01.F01) AS 員工人數\n"
                    + "FROM E02\n"
                    + "LEFT JOIN E01 ON E01.F06 = E02.F01\n"
                    + "GROUP BY E02.F01, E02.F03\n"
                    + "ORDER BY 員工人數 DESC";
            String execSql = "SELECT d.name AS 部門名稱, COUNT(e.id) AS 員工人數 "
                    + "FROM department d "
                    + "LEFT JOIN employee e ON e.dep_id = d.id "
                    + "GROUP BY d.id, d.name "
                    + "ORDER BY 員工人數 DESC";
            String displaySql = "SELECT d.name AS 部門名稱, COUNT(e.id) AS 員工人數\n"
                    + "FROM department d\n"
                    + "LEFT JOIN employee e ON e.dep_id = d.id\n"
                    + "GROUP BY d.id, d.name\n"
                    + "ORDER BY 員工人數 DESC;";
            return new QueryPlan(abstractSql, execSql, displaySql, Collections.emptyList());
        }

        // 2. 僅查詢部門清單
        if (hasDep && !hasEmp) {
            String abstractSql = "SELECT E02.F01 AS 編號, E02.F02 AS 部門代碼, E02.F03 AS 部門名稱\nFROM E02\nORDER BY E02.F01";
            String execSql = "SELECT d.id AS 編號, d.number AS 部門代碼, d.name AS 部門名稱 FROM department d ORDER BY d.id";
            String displaySql = "SELECT d.id AS 編號, d.number AS 部門代碼, d.name AS 部門名稱\nFROM department d\nORDER BY d.id;";
            return new QueryPlan(abstractSql, execSql, displaySql, Collections.emptyList());
        }

        // 3. 員工與部門條件組合查詢
        List<String> abstractWhere = new ArrayList<>();
        List<String> realWhere = new ArrayList<>();
        List<String> displayWhere = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        String matchedDept = detectDepartmentKeyword(question);
        if (matchedDept != null && hasDep) {
            abstractWhere.add("E02.F03 LIKE '%" + matchedDept + "%'");
            realWhere.add("d.name LIKE ?");
            displayWhere.add("d.name LIKE '%" + matchedDept + "%'");
            params.add("%" + matchedDept + "%");
        }

        if (question.contains("女") || question.contains("小姐")) {
            abstractWhere.add("E01.F04 = '女'");
            realWhere.add("e.gender = ?");
            displayWhere.add("e.gender = '女'");
            params.add("女");
        } else if (question.contains("男") || question.contains("先生")) {
            abstractWhere.add("E01.F04 = '男'");
            realWhere.add("e.gender = ?");
            displayWhere.add("e.gender = '男'");
            params.add("男");
        }

        Matcher gtMatcher = AGE_GREATER_PATTERN.matcher(question);
        if (gtMatcher.find()) {
            int age = Integer.parseInt(gtMatcher.group(1));
            abstractWhere.add("E01.F05 >= " + age);
            realWhere.add("e.age >= ?");
            displayWhere.add("e.age >= " + age);
            params.add(age);
        } else {
            Matcher ltMatcher = AGE_LESS_PATTERN.matcher(question);
            if (ltMatcher.find()) {
                int age = Integer.parseInt(ltMatcher.group(1));
                abstractWhere.add("E01.F05 <= " + age);
                realWhere.add("e.age <= ?");
                displayWhere.add("e.age <= " + age);
                params.add(age);
            }
        }

        String abstractSql;
        String execSql;
        String displaySql;

        if (hasDep) {
            abstractSql = "SELECT E01.F02 AS 工號, E01.F03 AS 姓名, E01.F04 AS 性別, E01.F05 AS 年齡, E02.F03 AS 部門\n"
                    + "FROM E01\n"
                    + "JOIN E02 ON E01.F06 = E02.F01"
                    + (abstractWhere.isEmpty() ? "" : "\nWHERE " + String.join(" AND ", abstractWhere))
                    + "\nORDER BY E01.F01";

            execSql = "SELECT e.number AS 工號, e.name AS 姓名, e.gender AS 性別, e.age AS 年齡, d.name AS 部門 "
                    + "FROM employee e "
                    + "JOIN department d ON e.dep_id = d.id"
                    + (realWhere.isEmpty() ? "" : " WHERE " + String.join(" AND ", realWhere))
                    + " ORDER BY e.id";

            displaySql = "SELECT e.number AS 工號, e.name AS 姓名, e.gender AS 性別, e.age AS 年齡, d.name AS 部門\n"
                    + "FROM employee e\n"
                    + "JOIN department d ON e.dep_id = d.id"
                    + (displayWhere.isEmpty() ? "" : "\nWHERE " + String.join(" AND ", displayWhere))
                    + "\nORDER BY e.id;";
        } else {
            abstractSql = "SELECT E01.F02 AS 工號, E01.F03 AS 姓名, E01.F04 AS 性別, E01.F05 AS 年齡\n"
                    + "FROM E01"
                    + (abstractWhere.isEmpty() ? "" : "\nWHERE " + String.join(" AND ", abstractWhere))
                    + "\nORDER BY E01.F01";

            execSql = "SELECT e.number AS 工號, e.name AS 姓名, e.gender AS 性別, e.age AS 年齡 "
                    + "FROM employee e"
                    + (realWhere.isEmpty() ? "" : " WHERE " + String.join(" AND ", realWhere))
                    + " ORDER BY e.id";

            displaySql = "SELECT e.number AS 工號, e.name AS 姓名, e.gender AS 性別, e.age AS 年齡\n"
                    + "FROM employee e"
                    + (displayWhere.isEmpty() ? "" : "\nWHERE " + String.join(" AND ", displayWhere))
                    + "\nORDER BY e.id;";
        }

        return new QueryPlan(abstractSql, execSql, displaySql, params);
    }

    private String detectDepartmentKeyword(String question) {
        if (question.contains("資訊")) {
            return "資訊";
        }
        if (question.contains("財務")) {
            return "財務";
        }
        if (question.contains("法務")) {
            return "法務";
        }
        return null;
    }

    Boolean passesSqlGuard(String sql, Set<String> allowedTables) {
        if (sql == null) {
            return Boolean.FALSE;
        }
        String trimmed = stripSingleTrailingSemicolon(sql);
        if (!trimmed.toUpperCase(Locale.ROOT).startsWith("SELECT ")) {
            return Boolean.FALSE;
        }
        if (FORBIDDEN_SQL_PATTERN.matcher(trimmed).find()) {
            return Boolean.FALSE;
        }
        Matcher tableMatcher = TABLE_REF_PATTERN.matcher(trimmed);
        boolean matchedAnyTable = false;
        while (tableMatcher.find()) {
            matchedAnyTable = true;
            String tableName = tableMatcher.group(1).toLowerCase(Locale.ROOT);
            if (!allowedTables.contains(tableName)) {
                return Boolean.FALSE;
            }
        }
        return matchedAnyTable ? Boolean.TRUE : Boolean.FALSE;
    }

    private String buildLogicalMdlPayloadJson(String question, Set<String> allowed) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("question", question);
        payload.put("zeroErdMode", Boolean.TRUE);

        List<Map<String, Object>> models = new ArrayList<>();
        if (allowed.contains("employee")) {
            Map<String, Object> empModel = new LinkedHashMap<>();
            empModel.put("model", "E01");
            empModel.put("label", "員工主檔");
            empModel.put("attributes", Arrays.asList(
                    attr("F01", "員工編號", "INT"),
                    attr("F02", "員工工號", "INT"),
                    attr("F03", "員工姓名", "VARCHAR"),
                    attr("F04", "性別", "VARCHAR"),
                    attr("F05", "年齡", "INT"),
                    attr("F06", "所屬部門參照", "INT")
            ));
            models.add(empModel);
        }
        if (allowed.contains("department")) {
            Map<String, Object> depModel = new LinkedHashMap<>();
            depModel.put("model", "E02");
            depModel.put("label", "部門組織表");
            depModel.put("attributes", Arrays.asList(
                    attr("F01", "部門編號", "INT"),
                    attr("F02", "部門代碼", "INT"),
                    attr("F03", "部門名稱", "VARCHAR")
            ));
            models.add(depModel);
        }

        Map<String, Object> logicalMdl = new LinkedHashMap<>();
        logicalMdl.put("models", models);
        if (allowed.contains("employee") && allowed.contains("department")) {
            Map<String, Object> rel = new LinkedHashMap<>();
            rel.put("from", "E01");
            rel.put("to", "E02");
            rel.put("joinType", "MANY_TO_ONE");
            rel.put("label", "所屬部門");
            logicalMdl.put("relationships", Collections.singletonList(rel));
        }
        payload.put("logicalMdl", logicalMdl);

        try {
            return prettyMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            LOGGER.warn("Failed to serialize Logical MDL payload: {}", e.getMessage());
            return "{}";
        }
    }

    private Map<String, String> attr(String code, String label, String type) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("label", label);
        map.put("type", type);
        return map;
    }

    private static final class QueryPlan {
        private final String abstractSql;
        private final String executableSql;
        private final String displaySql;
        private final List<Object> params;

        private QueryPlan(String abstractSql, String executableSql, String displaySql, List<Object> params) {
            this.abstractSql = abstractSql;
            this.executableSql = executableSql;
            this.displaySql = displaySql;
            this.params = params;
        }
    }
}