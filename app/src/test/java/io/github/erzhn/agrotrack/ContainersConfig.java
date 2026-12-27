package io.github.erzhn.agrotrack;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;

/** База и очередь для тестов: те же образы, что в compose.yaml. */
@TestConfiguration(proxyBeanMethods = false)
class ContainersConfig {

    private static final DockerImageName DATABASE = DockerImageName.parse("postgis/postgis:17-3.5")
            .asCompatibleSubstituteFor("postgres");

    /** @ServiceConnection сам передаёт приложению адрес, логин и пароль контейнера. */
    @Bean
    @ServiceConnection
    PostgreSQLContainer database() {
        return new PostgreSQLContainer(DATABASE);
    }

    @Bean
    @ServiceConnection
    RabbitMQContainer queue() {
        return new RabbitMQContainer("rabbitmq:4-management");
    }
}
