package io.github.erzhn.agrotrack.fleet;

/** Только что выданный ключ. Второй раз получить его нельзя. */
public record IssuedKey(TrackerView tracker, String key) {

    @Override
    public String toString() {
        return "IssuedKey[tracker=" + tracker + "]";
    }
}
