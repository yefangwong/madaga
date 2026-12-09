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

package io.github.yefangwong.csp.portal.compute.spi;

import io.github.yefangwong.csp.portal.compute.dto.ComputeNodeDTO;
import io.github.yefangwong.csp.portal.compute.dto.ComputeProbeResultDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Community 開源版 HTTP 算力探測轉接器（支援本機 Ollama 與 OpenAI-Compatible 端點）。
 * 100% 純 Java，短逾時保護（1500ms）避免阻塞請求執行緒。
 */
public class CommunityHttpComputeAdapter implements IComputeResourceAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(CommunityHttpComputeAdapter.class);
    private static final int CONNECT_TIMEOUT_MS = 1500;
    private static final int READ_TIMEOUT_MS = 1500;
    private static final int DEGRADED_THRESHOLD_MS = 1500;
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public ComputeProbeResultDTO probe(ComputeNodeDTO node) {
        ComputeProbeResultDTO result = new ComputeProbeResultDTO();
        result.setNodeId(node.getId());
        result.setNodeName(node.getNodeName());
        result.setProbedAt(LocalDateTime.now().format(TS_FMT));

        if (!Boolean.TRUE.equals(node.getEnabled())) {
            result.setReachable(Boolean.FALSE);
            result.setStatus("DISABLED");
            result.setLatencyMs(0);
            result.setMessage("節點已手動停用");
            return result;
        }

        String endpoint = node.getEndpointUrl();
        if (endpoint == null || endpoint.trim().isEmpty()) {
            result.setReachable(Boolean.FALSE);
            result.setStatus("CIRCUIT_OPEN");
            result.setLatencyMs(0);
            result.setMessage("端點 URL 未設定");
            return result;
        }

        long startMs = System.currentTimeMillis();
        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpoint.trim());
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            int httpCode = conn.getResponseCode();
            int latency = (int) Math.max(1L, System.currentTimeMillis() - startMs);

            // 2xx/401/403/404 皆表示端點網路可達（OpenAI-Compatible 根路徑常回 401/404）
            if (httpCode >= 200 && httpCode < 500) {
                result.setReachable(Boolean.TRUE);
                result.setLatencyMs(latency);
                result.setStatus(latency > DEGRADED_THRESHOLD_MS ? "DEGRADED" : "OK");
                result.setMessage("HTTP " + httpCode + " 探測成功 (" + latency + " ms)");
            } else {
                result.setReachable(Boolean.FALSE);
                result.setLatencyMs(latency);
                result.setStatus("CIRCUIT_OPEN");
                result.setMessage("端點回應異常 HTTP " + httpCode);
            }
        } catch (Exception ex) {
            int latency = (int) Math.max(1L, System.currentTimeMillis() - startMs);
            LOGGER.info("Compute node probe failed for [{}]: {}", node.getNodeName(), ex.getMessage());
            result.setReachable(Boolean.FALSE);
            result.setLatencyMs(latency);
            result.setStatus("CIRCUIT_OPEN");
            result.setMessage("連線失敗：" + ex.getClass().getSimpleName());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return result;
    }
}

