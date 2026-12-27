package io.github.erzhn.agrotrack.fleet;

public enum VehicleType {
    TRACTOR("Трактор"),
    COMBINE("Комбайн"),
    SPRAYER("Опрыскиватель"),
    TRUCK("Грузовик");

    private final String title;

    VehicleType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
