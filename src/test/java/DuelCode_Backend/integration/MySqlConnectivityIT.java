package DuelCode_Backend.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Real MySQL connectivity test. Disabled by default (no invented password,
 * no assumption a MySQL server is up). Enable with:
 *
 *   RUN_MYSQL_IT=true  DB_PASSWORD=<your_actual_mysql_password>  ./mvnw test
 *
 * Verifies JDBC connection + schema creation against a local MySQL 8 `duelcode` DB.
 * NOT used in the normal `mvn test` run (which uses H2).
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_IT", matches = "true")
class MySqlConnectivityIT {

    @DynamicPropertySource
    static void mysqlProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
            () -> "jdbc:mysql://localhost:3306/duelcode?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC");
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("spring.datasource.username", () -> "root");
        // Password provided by the user via env; never invented or hardcoded.
        registry.add("spring.datasource.password", () -> System.getenv("DB_PASSWORD"));
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.MySQLDialect");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @Autowired
    DataSource dataSource;

    @Test
    void connectsToMySql() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertTrue(connection.isValid(2), "MySQL connection should be valid");
            assertTrue(connection.getCatalog().equalsIgnoreCase("duelcode")
                || connection.getMetaData().getURL().contains("duelcode"),
                "connected database should be 'duelcode'");
        }
    }
}
