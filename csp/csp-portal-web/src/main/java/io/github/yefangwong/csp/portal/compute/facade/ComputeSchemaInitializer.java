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

package io.github.yefangwong.csp.portal.compute.facade;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * ComputeSchemaInitializer - 初始化 AI 算力資源管理 SQLite 資料表與開源版示範種子資料。
 */
@Component
public class ComputeSchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(ComputeSchemaInitializer.class);
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JdbcTemplate jdbcTemplate;

    public ComputeSchemaInitializer(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @PostConstruct
    public void initSchemaAndSeed() {
        try {
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS compute_resource_node (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "node_name TEXT NOT NULL UNIQUE, " +
                    "node_type TEXT NOT NULL, " +
                    "provider_type TEXT NOT NULL, " +
                    "endpoint_url TEXT NOT NULL, " +
                    "model_name TEXT NOT NULL, " +
                    "api_key_encrypted TEXT, " +
                    "status TEXT NOT NULL DEFAULT 'OK', " +
                    "latency_ms INTEGER, " +
                    "is_primary INTEGER NOT NULL DEFAULT 0, " +
                    "is_fallback INTEGER NOT NULL DEFAULT 0, " +
                    "enabled INTEGER NOT NULL DEFAULT 1, " +
                    "last_probed_at TEXT, " +
                    "remark TEXT, " +
                    "created_at TEXT, " +
                    "updated_at TEXT)"
            );

            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS compute_fault_event (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "severity TEXT NOT NULL, " +
                    "occurred_at TEXT NOT NULL, " +
                    "node_name TEXT NOT NULL, " +
                    "summary TEXT NOT NULL, " +
                    "status TEXT NOT NULL)"
            );

            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS compute_usage_record (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "billing_period TEXT NOT NULL, " +
                    "time_slot TEXT NOT NULL, " +
                    "node_name TEXT NOT NULL, " +
                    "node_type TEXT NOT NULL, " +
                    "feature_name TEXT NOT NULL, " +
                    "input_tokens INTEGER NOT NULL DEFAULT 0, " +
                    "output_tokens INTEGER NOT NULL DEFAULT 0, " +
                    "latency_ms INTEGER NOT NULL DEFAULT 0, " +
                    "tokens_per_sec REAL NOT NULL DEFAULT 0, " +
                    "success INTEGER NOT NULL DEFAULT 1, " +
                    "estimated_cost_usd REAL NOT NULL DEFAULT 0)"
            );

            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS compute_runtime_config (" +
                    "config_key TEXT PRIMARY KEY, " +
                    "config_value TEXT NOT NULL, " +
                    "updated_at TEXT)"
            );

            Integer cfgCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM compute_runtime_config WHERE config_key = 'ai_compute_enabled'",
                    Integer.class
            );
            if (cfgCount == null || cfgCount == 0) {
                // Default Zero-AI / Opt-in Mode: 預設關閉 AI 算力總開關 (OFF)
                jdbcTemplate.update(
                        "INSERT INTO compute_runtime_config (config_key, config_value, updated_at) VALUES (?, ?, ?)",
                        "ai_compute_enabled", "false", LocalDateTime.now().format(TS_FMT)
                );
            }

            Integer nodeCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM compute_resource_node", Integer.class);
            if (nodeCount == null || nodeCount == 0) {
                seedInitialNodes();
                seedInitialFaultEvents();
                seedInitialUsageRecords();
                log.info("[COMPUTE-INIT] Seeded Community Edition AI compute demo inventory, fault events, and usage records.");
            }
        } catch (Exception e) {
            log.warn("[COMPUTE-INIT] Failed to initialize compute tables: {}", e.getMessage());
        }
    }

    private void seedInitialNodes() {
        String now = LocalDateTime.now().format(TS_FMT);
        String sql = "INSERT INTO compute_resource_node " +
                "(node_name, node_type, provider_type, endpoint_url, model_name, api_key_encrypted, " +
                "status, latency_ms, is_primary, is_fallback, enabled, last_probed_at, remark, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        // Default Zero-AI 原則：所有節點初始 is_primary = 0（主力路由 = NONE），筆電本地端預設待機不載入模型
        jdbcTemplate.update(sql, "local-macbook-pro", "ON_PREM", "OLLAMA",
                "http://127.0.0.1:11434", "(預設待機不載入)", "",
                "STANDBY", null, 0, 1, 0, null, "MacBook Pro 筆電預設待機不載入本地模型（僅手動開啟時啟用）", now, now);

        jdbcTemplate.update(sql, "cloud-primary", "CLOUD", "OPENAI_COMPATIBLE",
                "https://api.openai.com/v1", "gpt-4o-mini", "",
                "OK", 420, 0, 0, 1, now, "雲端高精準度報表推理候選節點（未設為主力前不發起呼叫）", now, now);

        jdbcTemplate.update(sql, "cloud-fallback", "CLOUD", "OPENAI_COMPATIBLE",
                "https://api.openai.com/v1", "gpt-4o", "",
                "DEGRADED", 1480, 0, 0, 1, now, "高延遲警示中，建議僅於複雜查詢手動啟用", now, now);

        jdbcTemplate.update(sql, "gpu-lab-node-02", "EDGE", "VLLM",
                "http://192.168.1.50:8000/v1", "llama3.1:8b", "",
                "CIRCUIT_OPEN", 5000, 0, 0, 1, now, "內網實驗室邊緣 GPU 節點（連線逾時）", now, now);
    }

    private void seedInitialFaultEvents() {
        String sql = "INSERT INTO compute_fault_event (severity, occurred_at, node_name, summary, status) VALUES (?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql, "HIGH", "2026-12-09 10:15:22", "gpu-lab-node-02",
                "連續 3 次健康探測連線逾時 (>5s)，節點標記為熔斷", "CIRCUIT_OPEN");
        jdbcTemplate.update(sql, "MEDIUM", "2026-12-09 09:42:08", "cloud-fallback",
                "TTFT 延遲達 1480ms，超過預設門檻 1200ms", "WATCHING");
        jdbcTemplate.update(sql, "LOW", "2026-12-08 21:10:00", "local-mac-ollama",
                "管理員完成本地端節點手動驗證，恢復主力路由服務", "RESOLVED");
    }

    private void seedInitialUsageRecords() {
        String period = YearMonth.now().toString();
        String sql = "INSERT INTO compute_usage_record " +
                "(billing_period, time_slot, node_name, node_type, feature_name, " +
                "input_tokens, output_tokens, latency_ms, tokens_per_sec, success, estimated_cost_usd) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        jdbcTemplate.update(sql, period, "04:00", "local-mac-ollama", "ON_PREM", "語意萃取 (Ontology)", 180000, 24000, 115, 58.2, 1, 0.0);
        jdbcTemplate.update(sql, period, "08:00", "local-mac-ollama", "ON_PREM", "語意萃取 (Ontology)", 310000, 42000, 128, 56.4, 1, 0.0);
        jdbcTemplate.update(sql, period, "12:00", "local-mac-ollama", "ON_PREM", "語意萃取 (Ontology)", 460000, 54000, 134, 54.0, 1, 0.0);

        jdbcTemplate.update(sql, period, "04:00", "cloud-primary", "CLOUD", "智慧報表 (Text-to-SQL)", 95000, 32000, 390, 44.8, 1, 0.92);
        jdbcTemplate.update(sql, period, "08:00", "cloud-primary", "CLOUD", "智慧報表 (Text-to-SQL)", 165000, 58000, 430, 42.1, 1, 1.56);
        jdbcTemplate.update(sql, period, "12:00", "cloud-primary", "CLOUD", "智慧報表 (Text-to-SQL)", 190000, 70000, 445, 41.5, 1, 1.72);
        jdbcTemplate.update(sql, period, "16:00", "cloud-primary", "CLOUD", "報表欄位說明生成", 62000, 21000, 360, 46.2, 1, 0.58);
        jdbcTemplate.update(sql, period, "20:00", "cloud-fallback", "CLOUD", "智慧報表 (Text-to-SQL)", 45000, 14000, 1420, 28.5, 0, 0.42);
    }
}

