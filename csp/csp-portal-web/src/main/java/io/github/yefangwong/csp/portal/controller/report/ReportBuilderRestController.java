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

package io.github.yefangwong.csp.portal.controller.report;

import io.github.yefangwong.csp.portal.dto.report.ReportFilterCondition;
import io.github.yefangwong.csp.portal.dto.report.ReportMetricSpec;
import io.github.yefangwong.csp.portal.dto.report.ReportPreviewRequest;
import io.github.yefangwong.csp.portal.dto.report.ReportPreviewResponse;
import io.github.yefangwong.csp.portal.dto.report.ReportSortSpec;
import com.hongfang.csp.webframeworx.common.api.ApiCode;
import com.hongfang.csp.webframeworx.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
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

/**
 * 智慧報表產生器確定性預覽 API（零手寫 SQL、嚴格白名單欄位編譯、參數化查詢）。
 */
@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Report Builder API", description = "Cornelius BI 智慧報表產生器確定性查詢 API")
public class ReportBuilderRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReportBuilderRestController.class);

    private static final Set<String> ALLOWED_AGGREGATIONS = Collections.unmodifiableSet(
            new LinkedHashSet<>(Arrays.asList("COUNT", "AVG", "SUM", "MAX", "MIN")));

    private static final Map<String, FieldMeta> FIELD_CATALOG = createFieldCatalog();

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public ReportBuilderRestController(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @PostMapping("/preview")
    @Operation(summary = "依據視覺化報表結構化設定，確定性編譯並預覽真實資料")
    public ApiResult<ReportPreviewResponse> preview(@RequestBody ReportPreviewRequest request) {
        if (request == null || request.getTables() == null || request.getTables().isEmpty()) {
            return ApiResult.result(ApiCode.FAIL, "請至少選擇一張業務資料表", null);
        }

        Set<String> tables = new LinkedHashSet<>();
        for (String t : request.getTables()) {
            if (t != null) {
                String norm = t.trim().toLowerCase(Locale.ROOT);
                if ("employee".equals(norm) || "department".equals(norm)) {
                    tables.add(norm);
                } else {
                    return ApiResult.result(ApiCode.FAIL, "不支援或未授權之資料表：" + t, null);
                }
            }
        }
        if (tables.isEmpty()) {
            return ApiResult.result(ApiCode.FAIL, "請至少選擇一張授權資料表", null);
        }

        boolean hasEmp = tables.contains("employee");
        boolean hasDep = tables.contains("department");

        List<String> selectClauses = new ArrayList<>();
        List<String> groupClauses = new ArrayList<>();
        boolean isAggregateMode = request.getMetrics() != null && !request.getMetrics().isEmpty();

        if (isAggregateMode) {
            if (request.getGroupBy() != null) {
                for (String key : request.getGroupBy()) {
                    FieldMeta meta = resolveField(key, tables);
                    if (meta == null) {
                        return ApiResult.result(ApiCode.FAIL, "分組欄位不在白名單內：" + key, null);
                    }
                    selectClauses.add(meta.sqlExpr + " AS \"" + meta.label + "\"");
                    groupClauses.add(meta.sqlExpr);
                }
            }
            for (ReportMetricSpec metric : request.getMetrics()) {
                if (metric == null || metric.getFieldKey() == null || metric.getAggregation() == null) {
                    continue;
                }
                String agg = metric.getAggregation().trim().toUpperCase(Locale.ROOT);
                if (!ALLOWED_AGGREGATIONS.contains(agg)) {
                    return ApiResult.result(ApiCode.FAIL, "不支援的聚合函式：" + agg, null);
                }
                FieldMeta meta = resolveField(metric.getFieldKey(), tables);
                if (meta == null) {
                    return ApiResult.result(ApiCode.FAIL, "統計欄位不在白名單內：" + metric.getFieldKey(), null);
                }
                String safeAlias = sanitizeAlias(metric.getAlias(), aggLabel(agg) + meta.label);
                String expr = "AVG".equals(agg)
                        ? "ROUND(AVG(" + meta.sqlExpr + "), 1)"
                        : agg + "(" + meta.sqlExpr + ")";
                selectClauses.add(expr + " AS \"" + safeAlias + "\"");
            }
        } else {
            List<String> cols = request.getColumns();
            if (cols == null || cols.isEmpty()) {
                return ApiResult.result(ApiCode.FAIL, "請至少選擇一個輸出欄位", null);
            }
            for (String key : cols) {
                FieldMeta meta = resolveField(key, tables);
                if (meta == null) {
                    return ApiResult.result(ApiCode.FAIL, "輸出欄位不在白名單內：" + key, null);
                }
                selectClauses.add(meta.sqlExpr + " AS \"" + meta.label + "\"");
            }
        }

        if (selectClauses.isEmpty()) {
            return ApiResult.result(ApiCode.FAIL, "請至少選擇一個輸出欄位或統計指標", null);
        }

        String fromClause;
        if (hasEmp && hasDep) {
            fromClause = "FROM employee e LEFT JOIN department d ON e.dep_id = d.id";
        } else if (hasEmp) {
            fromClause = "FROM employee e";
        } else {
            fromClause = "FROM department d";
        }

        List<String> whereClauses = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        if (request.getFilters() != null) {
            for (ReportFilterCondition filter : request.getFilters()) {
                if (filter == null || filter.getFieldKey() == null || filter.getValue() == null || filter.getValue().trim().isEmpty()) {
                    continue;
                }
                FieldMeta meta = resolveField(filter.getFieldKey(), tables);
                if (meta == null) {
                    return ApiResult.result(ApiCode.FAIL, "篩選欄位不在白名單內：" + filter.getFieldKey(), null);
                }
                String op = filter.getOperator() == null ? "EQ" : filter.getOperator().trim().toUpperCase(Locale.ROOT);
                String val = filter.getValue().trim();
                if (!appendWhereClause(meta, op, val, whereClauses, params)) {
                    return ApiResult.result(ApiCode.FAIL, "不支援的篩選條件運算子或數值格式：" + op, null);
                }
            }
        }

        List<String> orderClauses = new ArrayList<>();
        if (request.getSorts() != null) {
            for (ReportSortSpec sort : request.getSorts()) {
                if (sort == null || sort.getFieldKey() == null || sort.getFieldKey().trim().isEmpty()) {
                    continue;
                }
                FieldMeta meta = resolveField(sort.getFieldKey(), tables);
                if (meta == null) {
                    return ApiResult.result(ApiCode.FAIL, "排序欄位不在白名單內：" + sort.getFieldKey(), null);
                }
                String dir = "DESC".equalsIgnoreCase(sort.getDirection()) ? "DESC" : "ASC";
                orderClauses.add(meta.sqlExpr + " " + dir);
            }
        }

        int safeLimit = (request.getLimit() != null && request.getLimit() > 0 && request.getLimit() <= 100)
                ? request.getLimit()
                : 20;

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(String.join(", ", selectClauses)).append(" ");
        sql.append(fromClause);
        if (!whereClauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", whereClauses));
        }
        if (!groupClauses.isEmpty()) {
            sql.append(" GROUP BY ").append(String.join(", ", groupClauses));
        }
        if (!orderClauses.isEmpty()) {
            sql.append(" ORDER BY ").append(String.join(", ", orderClauses));
        }
        sql.append(" LIMIT ").append(safeLimit);

        long startMs = System.currentTimeMillis();
        List<String> columnHeaders = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();

        jdbcTemplate.query(sql.toString(), rs -> {
            ResultSetMetaData meta = rs.getMetaData();
            int colCount = meta.getColumnCount();
            if (columnHeaders.isEmpty()) {
                for (int i = 1; i <= colCount; i++) {
                    columnHeaders.add(meta.getColumnLabel(i));
                }
            }
            List<String> row = new ArrayList<>(colCount);
            for (int i = 1; i <= colCount; i++) {
                Object val = rs.getObject(i);
                row.add(val == null ? "" : String.valueOf(val));
            }
            rows.add(row);
        }, params.toArray());

        long elapsedMs = System.currentTimeMillis() - startMs;

        ReportPreviewResponse resp = new ReportPreviewResponse();
        resp.setColumns(columnHeaders);
        resp.setRows(rows);
        resp.setRowCount(rows.size());
        resp.setExecutionTimeMs(elapsedMs);
        resp.setCompiledSummary("確定性白名單編譯通過（" + tables.size() + " 張表、" + selectClauses.size() + " 欄、LIMIT " + safeLimit + "）");

        LOGGER.info("Report preview executed in {} ms, returned {} rows", elapsedMs, rows.size());
        return ApiResult.ok(resp);
    }

    private boolean appendWhereClause(
            FieldMeta meta,
            String op,
            String rawVal,
            List<String> whereClauses,
            List<Object> params) {
        Object typedVal = rawVal;
        if (Boolean.TRUE.equals(meta.numeric)) {
            try {
                typedVal = Integer.parseInt(rawVal);
            } catch (NumberFormatException ex) {
                return false;
            }
        }
        switch (op) {
            case "EQ":
                whereClauses.add(meta.sqlExpr + " = ?");
                params.add(typedVal);
                return true;
            case "NEQ":
                whereClauses.add(meta.sqlExpr + " != ?");
                params.add(typedVal);
                return true;
            case "CONTAINS":
                whereClauses.add(meta.sqlExpr + " LIKE ?");
                params.add("%" + rawVal + "%");
                return true;
            case "GT":
                whereClauses.add(meta.sqlExpr + " > ?");
                params.add(typedVal);
                return true;
            case "GTE":
                whereClauses.add(meta.sqlExpr + " >= ?");
                params.add(typedVal);
                return true;
            case "LT":
                whereClauses.add(meta.sqlExpr + " < ?");
                params.add(typedVal);
                return true;
            case "LTE":
                whereClauses.add(meta.sqlExpr + " <= ?");
                params.add(typedVal);
                return true;
            default:
                return false;
        }
    }

    private FieldMeta resolveField(String key, Set<String> selectedTables) {
        if (key == null) {
            return null;
        }
        FieldMeta meta = FIELD_CATALOG.get(key.trim().toLowerCase(Locale.ROOT));
        if (meta == null || !selectedTables.contains(meta.table)) {
            return null;
        }
        return meta;
    }

    private String sanitizeAlias(String alias, String fallback) {
        if (alias == null || alias.trim().isEmpty()) {
            return fallback;
        }
        String cleaned = alias.trim().replaceAll("[\"'`;\\\\]", "");
        return cleaned.isEmpty() ? fallback : cleaned;
    }

    private String aggLabel(String agg) {
        switch (agg) {
            case "COUNT":
                return "筆數_";
            case "AVG":
                return "平均_";
            case "SUM":
                return "總和_";
            case "MAX":
                return "最大_";
            case "MIN":
                return "最小_";
            default:
                return "";
        }
    }

    private static Map<String, FieldMeta> createFieldCatalog() {
        Map<String, FieldMeta> map = new LinkedHashMap<>();
        map.put("employee.id", new FieldMeta("employee", "e.id", "員工編號", Boolean.TRUE));
        map.put("employee.number", new FieldMeta("employee", "e.number", "員工工號", Boolean.TRUE));
        map.put("employee.name", new FieldMeta("employee", "e.name", "員工姓名", Boolean.FALSE));
        map.put("employee.gender", new FieldMeta("employee", "e.gender", "性別", Boolean.FALSE));
        map.put("employee.age", new FieldMeta("employee", "e.age", "年齡", Boolean.TRUE));
        map.put("department.id", new FieldMeta("department", "d.id", "部門編號", Boolean.TRUE));
        map.put("department.number", new FieldMeta("department", "d.number", "部門代碼", Boolean.TRUE));
        map.put("department.name", new FieldMeta("department", "d.name", "部門名稱", Boolean.FALSE));
        return Collections.unmodifiableMap(map);
    }

    private static final class FieldMeta {
        private final String table;
        private final String sqlExpr;
        private final String label;
        private final Boolean numeric;

        private FieldMeta(String table, String sqlExpr, String label, Boolean numeric) {
            this.table = table;
            this.sqlExpr = sqlExpr;
            this.label = label;
            this.numeric = numeric;
        }
    }
}

