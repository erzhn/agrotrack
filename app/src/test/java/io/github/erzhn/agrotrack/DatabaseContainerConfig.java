package io.github.erzhn.agrotrack;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** База для тестов: тот же образ, что в compose.yaml. */
@TestConfiguration(proxyBeanMethods = false)
class DatabaseContainerConfig {

    private static final DockerImageName IMAGE = DockerImageName.parse("postgis/postgis:17-3.5")
            .asCompatibleSubstituteFor("postgres");

    /** @ServiceConnection сам передаёт приложению адрес, логин и пароль контейнера. */
    @Bean
    @ServiceConnection
    PostgreSQLContainer database() {
        return new PostgreSQLContainer(IMAGE);
    }
}
