package io.github.erzhn.agrotrack.fleet;

import java.time.Instant;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

/**
 * DynamicUpdate записывает только изменённые поля: если двое работают одновременно,
 * правка названия не вернёт машину из архива.
 */
@Entity
@DynamicUpdate
@Table(name = "vehicles")
class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleType type;

    @Column(name = "plate_number", nullable = false)
    private String plateNumber;

    @Column(name = "speed_limit_kmh", nullable = false)
    private int speedLimitKmh;

    @Column(nullable = false)
    private boolean archived;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Vehicle() {
    }

    Vehicle(VehicleForm form) {
        this.createdAt = Instant.now();
        update(form);
    }

    final void update(VehicleForm form) {
        this.name = form.getName().trim();
        this.type = form.getType();
        this.plateNumber = normalizePlate(form.getPlateNumber());
        this.speedLimitKmh = form.getSpeedLimitKmh();
    }

    void archive() {
        this.archived = true;
    }

    /** «01 kg 123» и «01KG123» это один и тот же номер. */
    static String normalizePlate(String plateNumber) {
        return plateNumber.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    Long getId() {
        return id;
    }

    String getName() {
        return name;
    }

    VehicleType getType() {
        return type;
    }

    String getPlateNumber() {
        return plateNumber;
    }

    int getSpeedLimitKmh() {
        return speedLimitKmh;
    }

    boolean isArchived() {
        return archived;
    }

    VehicleStatus getStatus() {
        return archived ? VehicleStatus.ARCHIVED : VehicleStatus.WAITING_FOR_DATA;
    }
}
