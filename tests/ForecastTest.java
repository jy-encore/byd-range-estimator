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
        close(f.value(),169.5);
        f.accept(12000,89,1,5,240);
        close(f.value(),169.5);
        f.accept(13000,88,1,5,240);
        close(f.value(),167.5);
        f.accept(14000,87,1.1,5,100);
        close(f.value(),165.4);
        f.accept(20000,87,30,5,100);
        close(f.value(),165.4);
        f.accept(20200,88,30,5,220);
        close(f.value(),165.4);
        f.accept(20500,87,30,5,215);
        close(f.value(),165.4);
        f.accept(21000,98,30,5,186);
        close(f.value(),186);
        f.accept(22000,98,30,8,180);
        close(f.display(22000),180);
        f.accept(23000,10,0,8,6);
        f.accept(24000,9,.1,8,2);
        if(f.value()>=3) throw new AssertionError("low SOC taper");
        f.accept(25000,8,.2,8,0);
        close(f.display(25000),0);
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
