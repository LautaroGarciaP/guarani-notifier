package ar.guaraninotifier.schedule;

import ar.guaraninotifier.config.AppConfig;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZonedDateTime;

public final class CheckWindow {

    private final boolean enabled;
    private final java.util.Set<DayOfWeek> days;
    private final LocalTime start;
    private final LocalTime end;
    private final java.time.ZoneId zone;

    public CheckWindow(AppConfig config) {
        this.enabled = config.checkWindowEnabled();
        this.days = config.checkWindowDays();
        this.start = config.checkWindowStart();
        this.end = config.checkWindowEnd();
        this.zone = config.checkWindowZone();
    }

    public boolean isOpen(Clock clock) {
        if (!enabled) {
            return true;
        }
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(zone));
        if (!days.contains(now.getDayOfWeek())) {
            return false;
        }
        LocalTime time = now.toLocalTime();
        if (end.equals(start)) {
            return true;
        }
        if (end.isAfter(start)) {
            return !time.isBefore(start) && time.isBefore(end);
        }
        return !time.isBefore(start) || time.isBefore(end);
    }
}
