package io.github.erzhn.agrotrack.fleet;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface TrackerRepository extends JpaRepository<Tracker, Long> {

    boolean existsBySerialNumber(String serialNumber);

    Optional<Tracker> findBySerialNumber(String serialNumber);

    Optional<Tracker> findByKeyId(String keyId);

    Optional<Tracker> findByVehicleId(Long vehicleId);

    /** Трекеры вместе с машинами одним запросом, а не по запросу на каждую строку. */
    @Query("select t from Tracker t left join fetch t.vehicle order by t.serialNumber")
    List<Tracker> findAllWithVehicles();
}
