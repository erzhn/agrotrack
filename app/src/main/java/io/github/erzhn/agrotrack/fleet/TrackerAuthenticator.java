package io.github.erzhn.agrotrack.fleet;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Узнаёт трекер по ключу. На этапе 3 этим воспользуется приём координат. */
@Service
public class TrackerAuthenticator {

    private final TrackerRepository trackers;

    TrackerAuthenticator(TrackerRepository trackers) {
        this.trackers = trackers;
    }

    /** Пустой результат: ключ неверный или уже заменён. */
    @Transactional(readOnly = true)
    public Optional<TrackerView> authenticate(String key) {
        return TrackerKey.parse(key)
                .flatMap(parsed -> trackers.findByKeyId(parsed.id())
                        .filter(tracker -> parsed.matches(tracker.getKeyHash())))
                .map(TrackerView::of);
    }
}
