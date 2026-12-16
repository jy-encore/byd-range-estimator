import dev.encore.bydspeed.DistanceForecast;
import dev.encore.bydspeed.RangeEstimator;

public class ForecastTest {
    static void close(double actual, double expected) {
        if (!(Math.abs(actual-expected)<1e-6)) throw new AssertionError(actual+" != "+expected);
    }
    public static void main(String[] args) {
        DistanceForecast f = new DistanceForecast();
        f.accept(0,90,0,5,170);
        for(int i=1;i<=10;i++) f.accept(i*1000,90,i*.1,5,170);
        close(f.value(),169);
        f.accept(11000,89,1,5,200);
        close(f.value(),168.95); // 1 km driven vs 2 expected, regardless of learning jump
        f.accept(12000,89,1,5,252);
        close(f.value(),168.95);
        DistanceForecast resumed = new DistanceForecast();
        resumed.restore(f.snapshot());
        f = resumed;
        f.accept(0,89,0,5,252);
        close(f.display(0),168.95);
        f.accept(1000,88,0,5,249);
        close(f.value(),165.95);
        f.accept(2000,89,0,5,252);
        f.accept(3000,88,0,5,249);
        close(f.value(),165.95);
        f.accept(4000,88,0.1,5,249);
        f.disconnect();
        f.accept(10000,86,0,5,243);
        close(f.value(),159.95);
        f.accept(11000,98,0,5,186);
        close(f.value(),186);
        f.accept(11000,98,0,8,180);
        close(f.display(11000),180);
        f.restore("NaN,76,8,3,0");
        f.accept(23000,10,0,8,6);
        close(f.value(),6);
        f.accept(24000,9,.1,8,2);
        if(f.value()>=3) throw new AssertionError("low SOC taper");
        f.accept(25000,8,.2,8,0);
        close(f.display(25000),0);
        RangeEstimator cold = new RangeEstimator();
        cold.setIntervalPoints(3);
        for(int i=0;i<3;i++) cold.restore(9,3);
        cold.restorePartial(2.8,1,3);
        cold.sample(0,84,0);
        for(int i=1;i<=13;i++) cold.sample(1000L*i,i<11?83:82,Math.min(i,11)*.1);
        close(cold.history().get(3).weight,.25);
        close(cold.efficiency(),.6*(2.75*9+.25*3.9)/9+.4*(27+.25*3.9)/9.75);
        cold.sample(14000,81,1.1);
        cold.sample(15000,81,1.1);
        cold.sample(16000,81,1.1);
        close(cold.progress(),0);
        DistanceForecast low = new DistanceForecast();
        low.accept(0,33,0,2,93);
        low.accept(1000,32,.1,2,60);
        if (!(low.value() < 92 && low.value() > 90)) throw new AssertionError("gradual convergence");
        RangeEstimator parked = new RangeEstimator();
        parked.sample(0,90,0);
        for(int i=1;i<=15;i++) parked.sample(i*1000L,i<13?89:88,.1);
        close(parked.progress(),1);
        close(parked.confirmedPoints(),1);
        RangeEstimator a=new RangeEstimator();
        a.restore(10.3,5); a.restore(7.5,5);
        close(a.efficiency(),1.78);
        for(int i=0;i<=202;i++) a.sample(i*1000L,80-i/100,Math.min(i,200)*.03);
        close(a.confirmedPoints(),2); close(a.confirmedKm(),6);
        RangeEstimator b=new RangeEstimator();
        b.restorePartial(a.confirmedKm(),a.confirmedPoints(),5);
        for(int i=0;i<=302;i++) b.sample(i*1000L,95-i/100,Math.min(i,300)*.02);
        close(b.history().size(),1); close(b.history().get(0).km,12);
        close(b.history().get(0).points,5); close(b.progress(),0);
        a.breakContinuity();
        a.sample(500000,95,0);
        close(a.progress(),2);
        a.setIntervalPoints(3);
        close(a.confirmedPoints(),0);
        a.restorePartial(6,2,5);
        close(a.progress(),0);
        a.restorePartial(6,2,3);
        a.clearHistory();
        close(a.progress(),0);
        System.out.println("ForecastTest: PASS");
    }
}
