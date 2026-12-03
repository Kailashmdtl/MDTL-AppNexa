package com.mdtl.appforge.application;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.assertj.core.api.Assertions.assertThat;

/** The "local" profile must start on a file-based H2 database, without SQL Server. */
@SpringBootTest(properties = "APPFORGE_H2_DIR=./target/h2-test")
@ActiveProfiles("local")
class LocalH2ProfileTest {

    @Autowired
    private DataSource dataSource;

    @Test
    void localProfileUsesH2File() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getURL()).startsWith("jdbc:h2:file:");
        }
    }
}
