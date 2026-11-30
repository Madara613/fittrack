package com.fittrack;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke test verifying that the Spring application context initializes successfully.
 * Uses an isolated in-memory H2 database configured inline to override any environment variables.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class BackendApplicationTests {

    @Autowired
    private DataSource dataSource;

    /**
     * Verifies that the Spring context loads without throwing bean creation or wiring exceptions.
     */
    @Test
    @DisplayName("Spring ApplicationContext should successfully load")
    void contextLoads() {
    }

    /**
     * Safety test ensuring the active datasource URL is an in-memory H2 database and never an external database.
     */
    @Test
    @DisplayName("Active datasource must start with 'jdbc:h2:'")
    void activeDatasourceMustBeH2() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            String url = connection.getMetaData().getURL();
            assertNotNull(url, "Datasource URL must not be null");
            assertTrue(url.startsWith("jdbc:h2:"), "Datasource URL must start with 'jdbc:h2:', found: " + url);
        }
    }
}
