package com.fittrack;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Component that performs an immediate fail-fast safety check during test context initialization.
 * Aborts test execution if the active database is not an in-memory H2 database.
 */
@Component
public class DatabaseSafetyChecker {

    private final DataSource dataSource;

    @Autowired
    public DatabaseSafetyChecker(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Inspects JDBC connection metadata and throws an exception if the URL does not begin with "jdbc:h2:".
     *
     * @throws SQLException if a database access error occurs
     * @throws IllegalStateException if the database is not H2
     */
    @PostConstruct
    public void verifyH2Database() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            String url = connection.getMetaData().getURL();
            if (url == null || !url.startsWith("jdbc:h2:")) {
                throw new IllegalStateException(
                        "CRITICAL: Active datasource URL is not an in-memory H2 database! Detected URL: " + url
                );
            }
        }
    }
}
