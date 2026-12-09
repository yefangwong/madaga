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

package io.github.yefangwong.csp.portal.compute.core;

/**
 * TxSubmitter - 集中事務提交引擎契約。
 * 實作層由外層 Spring 門面掛載 @Transactional 執行 UnitOfWork。
 */
public interface TxSubmitter {

    /**
     * 於單一事務內依序提交 UnitOfWork 中的所有變更語句。
     *
     * @param unitOfWork 變更收集袋
     * @return 總影響筆數
     */
    Integer submit(UnitOfWork unitOfWork);
}

