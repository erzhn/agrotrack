package io.github.erzhn.agrotrack.fleet;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import io.github.erzhn.agrotrack.IntegrationTest;
import io.github.erzhn.agrotrack.common.ConflictException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static io.github.erzhn.agrotrack.fleet.FleetTestData.vehicle;
import static org.assertj.core.api.Assertions.assertThat;

/** Здесь нет Transactional: потокам нужны настоящие отдельные транзакции. */
@IntegrationTest
class ConcurrentVehicleTest {

    private static final String PLATE = "01KG999RACE";

    @Autowired
    private VehicleService vehicles;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void removeVehicles() {
        jdbc.update("delete from vehicles where plate_number = ?", PLATE);
    }

    @Test
    void onlyOneOfSimultaneousRequestsWins() throws Exception {
        int threads = 5;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                String name = "Трактор " + i;
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        vehicles.create(vehicle(name, PLATE));
                        return true;
                    } catch (ConflictException e) {
                        return false;
                    }
                }));
            }
            start.countDown();
        }

        int created = 0;
        for (Future<Boolean> result : results) {
            created += result.get() ? 1 : 0;
        }
        assertThat(created).isEqualTo(1);
    }
}
