package io.github.erzhn.agrotrack.fleet;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TrackerForm {

    @NotBlank(message = "Введите серийный номер")
    @Size(max = 50, message = "Не длиннее 50 символов")
    private String serialNumber;

    /** Необязательно: трекер можно создать заранее и привязать позже. */
    private Long vehicleId;

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }
}
