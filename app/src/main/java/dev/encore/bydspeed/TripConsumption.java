package dev.encore.bydspeed;

/** Estimates consumption only over continuously observed portions of a trip. */
public final class TripConsumption {
    private long previousTime = -1;
    private double previousSoc, previousTrip, anchorSoc, anchorTrip;
    private double completedPoints, completedKm;
    private boolean hasReading;

    public void breakContinuity() {
        if (previousTime >= 0) {
            completedPoints += anchorSoc - previousSoc;
            completedKm += previousTrip - anchorTrip;
        }
        previousTime = -1;
    }

    private void reset() { previousTime = -1; completedPoints = completedKm = 0; }

    public void sample(long time, double soc, double trip) {
        if (!Double.isFinite(soc) || !Double.isFinite(trip) || soc < 0 || soc > 100 || trip < 0) {
            breakContinuity(); return;
        }
        if (hasReading && (trip < previousTrip || soc - previousSoc > 0.05)) reset();
        if (previousTime >= 0) {
            long dt = time - previousTime;
            double distance = trip - previousTrip, change = soc - previousSoc;
            // Charging or a new trip starts a new measurement period.
            if (distance < 0 || change > 0.05) reset();
            else if (dt <= 0 || dt > 5000 || distance > dt / 3600000.0 * 250 + 0.15 || change < -1.1)
                breakContinuity();
        }
        if (previousTime < 0) { anchorSoc = soc; anchorTrip = trip; }
        previousTime = time; previousSoc = soc; previousTrip = trip; hasReading = true;
    }

    public double consumption(double capacityKwh) {
        double points = completedPoints + (previousTime >= 0 ? anchorSoc - previousSoc : 0);
        double km = completedKm + (previousTime >= 0 ? previousTrip - anchorTrip : 0);
        // Avoid reporting zero consumption before the first observable SOC decline.
        return Double.isFinite(capacityKwh) && capacityKwh > 0 && points >= 1 && km >= 1
            ? capacityKwh * points / km : Double.NaN;
    }
}
