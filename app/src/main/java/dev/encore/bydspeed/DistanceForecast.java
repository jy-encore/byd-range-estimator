package dev.encore.bydspeed;

/** A distance budget. Only a new observation can spend distance or trigger a correction. */
public final class DistanceForecast {
    private double remaining = Double.NaN;
    private double lastSoc, lastTrip, drivenSinceDrop;
    private double lowSoc;
    private long lastTime = -1;
    private int lastReserve;
    private double shown = Double.NaN;
    private long shownAt;

    public void disconnect() { lastTime = -1; shown = Double.NaN; }
    public void clear() { disconnect(); remaining = Double.NaN; }

    public void accept(long time, double soc, double trip, int reserve, double theoretical) {
        if (!Double.isFinite(theoretical) || !Double.isFinite(trip) || !Double.isFinite(soc)) {
            clear();
            return;
        }
        double distance = trip - lastTrip;
        double drop = lastSoc - soc;
        long dt = time - lastTime;
        boolean continuous = lastTime >= 0 && dt > 0 && dt <= 5000 && distance >= 0
                && distance <= dt * 250 / 3600000.0 + 0.15;
        // Rebase when a trip starts, the reserve changes or the battery is recharged.
        // A reconnect at the same SOC and trip counter must not reprice the whole battery.
        boolean rebase = !Double.isFinite(remaining) || lastReserve != reserve || soc <= reserve
                || distance < 0 || soc - lowSoc >= 2 || drop > 1.1 || (!continuous && drop != 0);
        if (rebase) {
            remaining = theoretical;
            lowSoc = soc;
            drivenSinceDrop = 0;
            shown = remaining;
            shownAt = time;
        } else if (continuous) {
            drivenSinceDrop += distance;
            remaining = Math.max(0, remaining - distance);
            // Ignore a one-point rebound and its return to the previous level.
            drop = lowSoc - soc;
            if (drop > 0) {
                lowSoc = soc;
                double error = theoretical - remaining;
                double correction = Math.max(-2 * drop, Math.min(0.5 * drop, 0.15 * error));
                // Never reward stationary consumption. Taper excess range near the reserve.
                if (drivenSinceDrop == 0) correction = Math.min(correction, -Math.min(2 * drop, theoretical * drop / (soc - reserve)));
                drivenSinceDrop = 0;
                remaining = Math.max(0, remaining + correction);
                double usable = soc - reserve;
                if (usable < 5 && remaining > theoretical)
                    remaining = theoretical + (remaining - theoretical) * usable / 5;
            }
        }
        lastTime = time;
        lastTrip = trip;
        lastSoc = soc;
        lastReserve = reserve;
    }

    public double value() { return remaining; }

    public double display(long now) {
        if (!Double.isFinite(shown) || remaining == 0) shown = remaining;
        else shown += (remaining - shown) * (1 - Math.exp(-Math.max(0, now - shownAt) / 8000.0));
        shownAt = now;
        return shown;
    }
}
