package io.github.erzhn.agrotrack.fleet;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

/**
 * DynamicUpdate записывает только изменённые поля: если двое работают одновременно,
 * выключение трекера не вернёт старый ключ.
 */
@Entity
@DynamicUpdate
@Table(name = "trackers")
class Tracker {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "serial_number", nullable = false, updatable = false)
    private String serialNumber;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @Column(name = "key_id", nullable = false)
    private String keyId;

    @Column(name = "key_hash", nullable = false)
    private String keyHash;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Tracker() {
    }

    Tracker(String serialNumber, TrackerKey key) {
        this.serialNumber = serialNumber;
        this.createdAt = Instant.now();
        replaceKey(key);
    }

    /** Прежний ключ перестаёт действовать сразу: его номера в базе больше нет. */
    final void replaceKey(TrackerKey key) {
        this.keyId = key.id();
        this.keyHash = key.hash();
    }

    void attachTo(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    void detach() {
        this.vehicle = null;
    }

    void setActive(boolean active) {
        this.active = active;
    }

    Long getId() {
        return id;
    }

    String getSerialNumber() {
        return serialNumber;
    }

    Vehicle getVehicle() {
        return vehicle;
    }

    String getKeyHash() {
        return keyHash;
    }

    boolean isActive() {
        return active;
    }
}
