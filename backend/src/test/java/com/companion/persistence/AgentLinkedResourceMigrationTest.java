package com.companion.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;

class AgentLinkedResourceMigrationTest {

    @Test
    void upgradesExistingAgentRunsWithoutBreakingOldRows() throws Exception {
        String url = "jdbc:h2:mem:agent_v28;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/V27__add_agent_core.sql"));
            statement.executeUpdate("INSERT INTO t_agent_run(user_id,request_id,goal,status,create_time,update_time) "
                    + "VALUES(1,'legacy','legacy goal','COMPLETED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");

            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/V28__add_agent_linked_resource.sql"));

            try (ResultSet rs = statement.executeQuery(
                    "SELECT linked_resource_type, linked_resource_id, linked_resource_name FROM t_agent_run WHERE id=1")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString(1)).isNull();
                assertThat(rs.getObject(2)).isNull();
                assertThat(rs.getString(3)).isNull();
            }

            statement.executeUpdate("UPDATE t_agent_run SET linked_resource_type='WORLD', "
                    + "linked_resource_id=3, linked_resource_name='雨夜旧书店' WHERE id=1");
            try (ResultSet rs = statement.executeQuery(
                    "SELECT linked_resource_type, linked_resource_id, linked_resource_name FROM t_agent_run WHERE id=1")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString(1)).isEqualTo("WORLD");
                assertThat(rs.getLong(2)).isEqualTo(3L);
                assertThat(rs.getString(3)).isEqualTo("雨夜旧书店");
            }
        }
    }
}
