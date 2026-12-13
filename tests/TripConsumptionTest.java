import dev.encore.bydspeed.TripConsumption;
public class TripConsumptionTest {
    static void check(boolean b) { if (!b) throw new AssertionError(); }
    public static void main(String[] args) {
        TripConsumption m = new TripConsumption();
        m.sample(0,80,17.5);
        check(Double.isNaN(m.consumption(60)));
        for(int i=1;i<=100;i++) m.sample(i*1000,80-Math.floor(i/100.0),17.5+i*.03);
        check(Math.abs(m.consumption(60)-20)<1e-8);
        check(Math.abs(m.consumption(90)-30)<1e-8);
        check(Double.isNaN(m.consumption(0)));
        m.breakContinuity();
        m.sample(200000,77,30); // unobserved travel must not enter numerator or denominator
        check(Math.abs(m.consumption(60)-20)<1e-8);
        m.breakContinuity();
        m.sample(300000,77,0); // trip reset across a gap
        check(Double.isNaN(m.consumption(60)));
        m.sample(301000,90,0); // charging
        check(Double.isNaN(m.consumption(60)));
        System.out.println("TripConsumptionTest: PASS");
    }
}
