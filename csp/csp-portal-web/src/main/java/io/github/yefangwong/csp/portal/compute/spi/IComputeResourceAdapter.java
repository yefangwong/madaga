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

/**
 * Open-Core SPI：抽象不同異質 AI 算力節點（Ollama / vLLM / OpenAI-Compatible / Edge）之健康探測與呼叫契約。
 */
public interface IComputeResourceAdapter {

    /**
     * 探測單一算力節點可用性與首字/連線延遲。
     *
     * @param node 算力節點定義
     * @return 探測結果
     */
    ComputeProbeResultDTO probe(ComputeNodeDTO node);
}

