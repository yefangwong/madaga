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
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;

/**
 * SpringTxSubmitter - 集中事務提交引擎實作（外層掛載 @Transactional）。
 */
@Component
public class SpringTxSubmitter implements TxSubmitter {

    private final JdbcTemplate jdbcTemplate;

    public SpringTxSubmitter(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer submit(UnitOfWork unitOfWork) {
        if (unitOfWork == null || Boolean.TRUE.equals(unitOfWork.isEmpty())) {
            return 0;
        }
        int totalAffected = 0;
        for (SqlStatement stmt : unitOfWork.getStatements()) {
            totalAffected += jdbcTemplate.update(stmt.getSql(), stmt.getParameters().toArray());
        }
        return totalAffected;
    }
}

