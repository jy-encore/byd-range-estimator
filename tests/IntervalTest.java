import dev.encore.bydspeed.RangeEstimator;

public class IntervalTest {
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    static void feed(RangeEstimator model, int points) {
        model.sample(0, 80, 0);
        for (int i = 1; i <= points * 100; i++)
            model.sample(i * 1000L, 80 - Math.floor(i / 100.0), i * 0.03);
        model.sample(points * 100000L + 1000, 80 - points, points * 3);
        model.sample(points * 100000L + 2000, 80 - points, points * 3);
    }
    public static void main(String[] args) {
        for (int interval = 1; interval <= 10; interval++) {
            RangeEstimator model = new RangeEstimator();
            model.setIntervalPoints(interval);
            if (interval > 1) {
                feed(model, interval - 1);
                check(model.history().isEmpty(), "must wait for selected threshold");
                model = new RangeEstimator();
                model.setIntervalPoints(interval);
            }
            feed(model, interval);
            check(model.history().size() == 1, "one block at " + interval);
            check(Math.abs(model.efficiency() - 3) < 1e-8, "efficiency");
        }
        RangeEstimator model = new RangeEstimator();
        model.restore(3, 1);
        model.restore(30, 10);
        check(model.history().size() == 2 && model.efficiency() == 3, "restore mixed intervals");
        model.sample(0, 80, 0);
        model.sample(1000, 79, 0.03);
        model.setIntervalPoints(5);
        check(model.progress() == 1, "unchanged setting preserves progress");
        model.setIntervalPoints(1);
        check(model.progress() == 0 && model.history().size() == 2, "change resets only unfinished block");
        model.sample(2000, 79, 0.06);
        check(model.history().size() == 2, "new anchor cannot complete old block");
        for (int invalid : new int[]{0, 11}) {
            try { model.setIntervalPoints(invalid); throw new AssertionError("invalid accepted"); }
            catch (IllegalArgumentException expected) { }
        }
        System.out.println("IntervalTest: PASS");
    }
}
