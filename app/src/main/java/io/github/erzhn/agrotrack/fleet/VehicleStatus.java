package io.github.erzhn.agrotrack.fleet;

/** «Едет», «Стоит» и «Нет связи» появятся вместе с приёмом координат. */
public enum VehicleStatus {
    WAITING_FOR_DATA("Ожидает данных"),
    ARCHIVED("В архиве");

    private final String title;

    VehicleStatus(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
