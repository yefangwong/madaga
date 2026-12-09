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

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.List;

/**
 * JdbcSqlExecutor - ISqlExecutor 之外層 Spring JDBC 適配器。
 */
@Component
public class JdbcSqlExecutor implements ISqlExecutor {

    private final JdbcTemplate jdbcTemplate;

    public JdbcSqlExecutor(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
        return jdbcTemplate.query(sql, (rs, rowNum) -> reader.read(rs), params);
    }
}

