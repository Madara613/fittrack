package com.fittrack;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying that DatabaseSafetyChecker prevents test execution against non-H2 databases.
 * Uses standard dynamic reflection proxies to ensure seamless compatibility across all JVM versions.
 */
class DatabaseSafetyCheckerTest {

    private DataSource createStubDataSource(String jdbcUrl) {
        DatabaseMetaData metaData = (DatabaseMetaData) Proxy.newProxyInstance(
                DatabaseMetaData.class.getClassLoader(),
                new Class<?>[]{DatabaseMetaData.class},
                (proxy, method, args) -> {
                    if ("getURL".equals(method.getName())) {
                        return jdbcUrl;
                    }
                    return null;
                }
        );

        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("getMetaData".equals(method.getName())) {
                        return metaData;
                    }
                    return null;
                }
        );

        return (DataSource) Proxy.newProxyInstance(
                DataSource.class.getClassLoader(),
                new Class<?>[]{DataSource.class},
                (proxy, method, args) -> {
                    if ("getConnection".equals(method.getName())) {
                        return connection;
                    }
                    return null;
                }
        );
    }

    @Test
    @DisplayName("verifyH2Database succeeds when datasource URL starts with jdbc:h2:")
    void shouldPassWhenUrlStartsWithJdbcH2() {
        DataSource dataSource = createStubDataSource("jdbc:h2:mem:testdb");
        DatabaseSafetyChecker checker = new DatabaseSafetyChecker(dataSource);
        assertDoesNotThrow(checker::verifyH2Database);
    }

    @Test
    @DisplayName("verifyH2Database throws IllegalStateException when datasource URL is PostgreSQL")
    void shouldFailWhenUrlIsNotH2() {
        DataSource dataSource = createStubDataSource("jdbc:postgresql://aws-0-ap-south-1.pooler.supabase.com:5432/postgres");
        DatabaseSafetyChecker checker = new DatabaseSafetyChecker(dataSource);
        IllegalStateException ex = assertThrows(IllegalStateException.class, checker::verifyH2Database);
        assertTrue(ex.getMessage().contains("Active datasource URL is not an in-memory H2 database"));
    }

    @Test
    @DisplayName("verifyH2Database throws IllegalStateException when datasource URL is null")
    void shouldFailWhenUrlIsNull() {
        DataSource dataSource = createStubDataSource(null);
        DatabaseSafetyChecker checker = new DatabaseSafetyChecker(dataSource);
        assertThrows(IllegalStateException.class, checker::verifyH2Database);
    }
}
