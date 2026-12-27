package io.github.erzhn.agrotrack.simulator;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

/**
 * Настройки из переменных окружения.
 *
 * @param duration сколько работать; ноль: пока не остановят
 * @param seed     начало для случайных чисел: с тем же числом машины поведут себя так же
 */
record Settings(URI target, String keySeed, int vehicles, Duration interval, Duration duration, long seed) {

    static final int MAX_VEHICLES = 25;

    static Settings from(Map<String, String> environment) {
        String keySeed = environment.getOrDefault("DEMO_KEY_SEED", "");
        if (keySeed.isBlank()) {
            throw new IllegalArgumentException("Не задан DEMO_KEY_SEED: возьмите то же значение, что у приложения");
        }
        return new Settings(
                URI.create(environment.getOrDefault("TARGET_URL", "http://localhost:8080")),
                keySeed,
                number(environment, "SIM_VEHICLES", MAX_VEHICLES, 1, MAX_VEHICLES),
                Duration.ofSeconds(number(environment, "SIM_INTERVAL_SECONDS", 5, 1, 3600)),
                Duration.ofSeconds(number(environment, "SIM_DURATION_SECONDS", 0, 0, 86_400)),
                number(environment, "SIM_SEED", 1, 0, Integer.MAX_VALUE));
    }

    private static int number(Map<String, String> environment, String name, int byDefault, int min, int max) {
        String text = environment.getOrDefault(name, "");
        if (text.isBlank()) {
            return byDefault;
        }
        try {
            int value = Integer.parseInt(text.trim());
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException e) {
            // Сообщение ниже одинаково для букв и для неподходящего числа.
        }
        throw new IllegalArgumentException(name + ": нужно целое число от " + min + " до " + max);
    }
}
