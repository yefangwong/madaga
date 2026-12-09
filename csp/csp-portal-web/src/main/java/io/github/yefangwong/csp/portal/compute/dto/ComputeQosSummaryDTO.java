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
 * 即時效能與 QoS 監控摘要 DTO（Community 24h 版）。
 */
public class ComputeQosSummaryDTO {

    private String timeRange;
    private Integer avgTtftMs;
    private Double avgTokensPerSec;
    private Double successRatePct;
    private List<TrendPoint> trendPoints;
    private List<ModuleLatency> moduleLatencies;

    public static class TrendPoint {
        private String timeLabel;
        private Integer localTtftMs;
        private Integer cloudTtftMs;

        public TrendPoint() {
        }

        public TrendPoint(String timeLabel, Integer localTtftMs, Integer cloudTtftMs) {
            this.timeLabel = timeLabel;
            this.localTtftMs = localTtftMs;
            this.cloudTtftMs = cloudTtftMs;
        }

        public String getTimeLabel() {
            return timeLabel;
        }

        public void setTimeLabel(String timeLabel) {
            this.timeLabel = timeLabel;
        }

        public Integer getLocalTtftMs() {
            return localTtftMs;
        }

        public void setLocalTtftMs(Integer localTtftMs) {
            this.localTtftMs = localTtftMs;
        }

        public Integer getCloudTtftMs() {
            return cloudTtftMs;
        }

        public void setCloudTtftMs(Integer cloudTtftMs) {
            this.cloudTtftMs = cloudTtftMs;
        }
    }

    public static class ModuleLatency {
        private String moduleName;
        private Integer avgLatencyMs;
        private Double successRatePct;
        private Integer requestCount;

        public ModuleLatency() {
        }

        public ModuleLatency(String moduleName, Integer avgLatencyMs, Double successRatePct, Integer requestCount) {
            this.moduleName = moduleName;
            this.avgLatencyMs = avgLatencyMs;
            this.successRatePct = successRatePct;
            this.requestCount = requestCount;
        }

        public String getModuleName() {
            return moduleName;
        }

        public void setModuleName(String moduleName) {
            this.moduleName = moduleName;
        }

        public Integer getAvgLatencyMs() {
            return avgLatencyMs;
        }

        public void setAvgLatencyMs(Integer avgLatencyMs) {
            this.avgLatencyMs = avgLatencyMs;
        }

        public Double getSuccessRatePct() {
            return successRatePct;
        }

        public void setSuccessRatePct(Double successRatePct) {
            this.successRatePct = successRatePct;
        }

        public Integer getRequestCount() {
            return requestCount;
        }

        public void setRequestCount(Integer requestCount) {
            this.requestCount = requestCount;
        }
    }

    public String getTimeRange() {
        return timeRange;
    }

    public void setTimeRange(String timeRange) {
        this.timeRange = timeRange;
    }

    public Integer getAvgTtftMs() {
        return avgTtftMs;
    }

    public void setAvgTtftMs(Integer avgTtftMs) {
        this.avgTtftMs = avgTtftMs;
    }

    public Double getAvgTokensPerSec() {
        return avgTokensPerSec;
    }

    public void setAvgTokensPerSec(Double avgTokensPerSec) {
        this.avgTokensPerSec = avgTokensPerSec;
    }

    public Double getSuccessRatePct() {
        return successRatePct;
    }

    public void setSuccessRatePct(Double successRatePct) {
        this.successRatePct = successRatePct;
    }

    public List<TrendPoint> getTrendPoints() {
        return trendPoints;
    }

    public void setTrendPoints(List<TrendPoint> trendPoints) {
        this.trendPoints = trendPoints;
    }

    public List<ModuleLatency> getModuleLatencies() {
        return moduleLatencies;
    }

    public void setModuleLatencies(List<ModuleLatency> moduleLatencies) {
        this.moduleLatencies = moduleLatencies;
    }
}

