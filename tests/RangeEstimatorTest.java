import dev.encore.bydspeed.RangeEstimator;
public class RangeEstimatorTest {
 static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
 static void close(double a,double b){check(Math.abs(a-b)<1e-8,a+" != "+b);}
 static long drive(RangeEstimator m,long t,double soc,double trip){
  m.sample(t,soc,trip);
  for(int i=1;i<=500;i++)m.sample(t+i*1000,soc-Math.floor(i/100.0),trip+i*0.03);
  m.sample(t+501000,soc-5,trip+15);m.sample(t+502000,soc-5,trip+15);return t+502000;
 }
 public static void main(String[] args){
  RangeEstimator m=new RangeEstimator();check(Double.isNaN(m.estimate(60,5)),"no fabricated estimate");
  long t=drive(m,1000,70,0);close(m.efficiency(),3);close(m.estimate(60,5),165);close(m.estimate(3,5),0);
  check(m.history().size()==1,"block accepted once");
  m.sample(t+1000,71,15);check(m.progress()==0,"charging resets");
  m.sample(t+2000,71,0);check(m.progress()==0,"trip reset");
  m.sample(t+20000,66,1);check(m.progress()==0,"gap not learned");
  m.sample(t+21000,Double.NaN,1);check(m.progress()==0,"invalid resets");
  RangeEstimator n=new RangeEstimator();n.restore(30,10);n.restore(10,5);close(n.efficiency(),40.0/15);
  n.restore(100000,5);check(n.history().size()==2,"invalid persistence rejected");
  RangeEstimator glitch=new RangeEstimator();glitch.sample(0,80,0);glitch.sample(1000,70,0.03);check(glitch.history().isEmpty(),"SOC jump rejected");
  RangeEstimator slow=new RangeEstimator();slow.sample(0,80,0);slow.sample(1000,80,20);check(slow.progress()==0&&slow.history().isEmpty(),"distance jump rejected");
  System.out.println("RangeEstimatorTest: PASS");
 }
}
