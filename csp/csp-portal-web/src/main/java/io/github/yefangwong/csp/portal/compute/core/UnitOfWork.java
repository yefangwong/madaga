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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * UnitOfWork - 記憶體變更收集袋（Martin Fowler PoEAA 標準名）。
 * 100% 純 Java POJO，零 Spring 依賴。
 */
public class UnitOfWork {

    private final List<SqlStatement> statements = new ArrayList<>();

    public UnitOfWork register(String sql, Object... params) {
        statements.add(new SqlStatement(sql, params == null ? Collections.emptyList() : Arrays.asList(params)));
        return this;
    }

    public List<SqlStatement> getStatements() {
        return Collections.unmodifiableList(statements);
    }

    public Boolean isEmpty() {
        return statements.isEmpty();
    }
}

