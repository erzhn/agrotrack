package io.github.erzhn.agrotrack.fleet;

public enum VehicleStatus {
    MOVING("Едет"),
    STOPPED("Стоит"),
    NO_CONNECTION("Нет связи"),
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
