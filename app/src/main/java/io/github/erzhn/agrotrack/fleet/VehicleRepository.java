package io.github.erzhn.agrotrack.fleet;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByPlateNumber(String plateNumber);

    /** Поиск по части названия или госномера. Пустая строка подходит всем. */
    @Query("""
            select v from Vehicle v
            where v.archived = :archived
              and (locate(:text, lower(v.name)) > 0 or locate(:text, lower(v.plateNumber)) > 0)
            order by v.name, v.id
            """)
    List<Vehicle> search(boolean archived, String text);

    /** Машины, к которым можно подключить трекер. */
    @Query("""
            select v from Vehicle v
            where v.archived = false
              and not exists (select t.id from Tracker t where t.vehicle = v)
            order by v.name, v.id
            """)
    List<Vehicle> findWithoutTracker();
}
