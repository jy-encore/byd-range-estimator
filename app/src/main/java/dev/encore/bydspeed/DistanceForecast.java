package dev.encore.bydspeed;

/** Distance budget. Persist model state, never the animated display or boot-relative clock. */
public final class DistanceForecast {
    private double remaining = Double.NaN;
    private double lastTrip, drivenSinceDrop, lowSoc, efficiency;
    private long lastTime = -1;
    private int lastReserve;
    private double shown = Double.NaN;
    private long shownAt;

    public void disconnect() { lastTime = -1; shown = Double.NaN; }
    public void clear() { disconnect(); remaining = Double.NaN; }

    public String snapshot() {
        if (!Double.isFinite(remaining)) return null;
        return remaining + "," + lowSoc + "," + lastReserve + "," + efficiency + "," + drivenSinceDrop;
    }

    public void restore(String saved) {
        clear();
        if (saved == null) return;
        String[] fields = saved.split(",", -1);
        if (fields.length != 5) return;
        try {
            double km = Double.parseDouble(fields[0]), low = Double.parseDouble(fields[1]);
            int reserve = Integer.parseInt(fields[2]);
            double rate = Double.parseDouble(fields[3]), driven = Double.parseDouble(fields[4]);
            if (!(km >= 0 && km <= 3000 && low >= 0 && low <= 100 && reserve >= 0 && reserve <= 100
                    && rate >= 0 && rate <= 30 && driven >= 0 && driven <= 3000)) return;
            remaining = km;
            lowSoc = low;
            lastReserve = reserve;
            efficiency = rate;
            drivenSinceDrop = driven;
        } catch (NumberFormatException ignored) { /* Initialize from history on next sample. */ }
    }

    public void accept(long time, double soc, double trip, int reserve, double theoretical) {
        if (!Double.isFinite(theoretical) || theoretical < 0 || !Double.isFinite(trip) || trip < 0
                || !(soc >= 0 && soc <= 100)) {
            disconnect();
            return;
        }
        double usable = soc - reserve;
        double rate = usable > 0 ? theoretical / usable : 0;
        double distance = trip - lastTrip;
        long dt = time - lastTime;
        boolean continuous = lastTime >= 0 && dt > 0 && dt <= 5000 && distance >= 0
                && distance <= dt * 250 / 3600000.0 + 0.15;
        if (!Double.isFinite(remaining) || lastReserve != reserve || usable <= 0 || soc - lowSoc >= 2) {
            remaining = usable <= 0 ? 0 : theoretical;
            lowSoc = soc;
            drivenSinceDrop = 0;
            shown = remaining;
            shownAt = time;
        } else {
            if (continuous) {
                drivenSinceDrop += distance;
                remaining = Math.max(0, remaining - distance);
            }
            double drop = lowSoc - soc;
            if (drop > 0) {
                double deviation = drivenSinceDrop - efficiency * drop;
                // Do not charge twice for distance already spent before a gap.
                double correction = !continuous || drop > 1.1 || drivenSinceDrop == 0
                        ? Math.min(0, deviation)
                        : Math.max(-0.5 * drop, Math.min(0.3 * drop, 0.05 * deviation));
                remaining = Math.max(0, remaining + correction);
                // Bleed off excess gradually before the final five points.
                if (usable <= 30 && remaining > theoretical) {
                    double fraction = Math.min(usable / 5, usable / (usable + drop));
                    remaining = theoretical + (remaining - theoretical) * fraction;
                }
                lowSoc = soc;
                drivenSinceDrop = 0;
            }
        }
        lastTime = time;
        lastTrip = trip;
        lastReserve = reserve;
        efficiency = rate;
    }

    public double value() { return remaining; }

    public double display(long now) {
        if (!Double.isFinite(shown) || remaining == 0) shown = remaining;
        else shown += (remaining - shown) * (1 - Math.exp(-Math.max(0, now - shownAt) / 8000.0));
        shownAt = now;
        return shown;
    }
}
