package io.github.erzhn.agrotrack.fleet;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Что вводит администратор. Одни и те же правила действуют для страницы и для REST. */
public class VehicleForm {

    @NotBlank(message = "Введите название")
    @Size(max = 100, message = "Не длиннее 100 символов")
    private String name;

    @NotNull(message = "Выберите тип")
    private VehicleType type;

    @NotBlank(message = "Введите госномер")
    @Size(max = 20, message = "Не длиннее 20 символов")
    private String plateNumber;

    @NotNull(message = "Введите лимит скорости")
    @Min(value = 5, message = "От 5 до 120 км/ч")
    @Max(value = 120, message = "От 5 до 120 км/ч")
    private Integer speedLimitKmh;

    public VehicleForm() {
    }

    VehicleForm(Vehicle vehicle) {
        this.name = vehicle.getName();
        this.type = vehicle.getType();
        this.plateNumber = vehicle.getPlateNumber();
        this.speedLimitKmh = vehicle.getSpeedLimitKmh();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public VehicleType getType() {
        return type;
    }

    public void setType(VehicleType type) {
        this.type = type;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public Integer getSpeedLimitKmh() {
        return speedLimitKmh;
    }

    public void setSpeedLimitKmh(Integer speedLimitKmh) {
        this.speedLimitKmh = speedLimitKmh;
    }
}
