package dev.encore.bydspeed;

import java.util.*;

/** SOC is in percentage points; observations are continuous, non-overlapping discharge blocks. */
public final class RangeEstimator {
    public static final class Block {
        public final double km, points, weight;
        public Block(double km, double points, double weight) {
            this.km = km;
            this.points = points;
            this.weight = weight;
        }
    }
    private final List<Block> blocks=new ArrayList<>();
    private long previousTime=-1;
    private double previousSoc,previousTrip,anchorSoc,anchorTrip;
    private boolean anchored;
    private double carryKm, carryPoints;
    private double confirmedKm, confirmedPoints;
    private double stableTrip, stableSoc;
    private double candidateSoc=Double.NaN;
    private int candidateCount;
    private int intervalPoints=5;
    public void setIntervalPoints(int points){
        if(points<1||points>10)throw new IllegalArgumentException("Interval must be 1–10");
        if(intervalPoints!=points){intervalPoints=points;discardPartial();reason="学习区间已调整，重新积累";}
    }
    public int intervalPoints(){return intervalPoints;}
    public String reason="等待连续采样";
    public void restore(double km,double points){ restore(km, points, 1); }
    public void restore(double km, double points, double weight) {
        if (!(weight > 0 && weight <= 1)) weight = 1;
        if(Double.isFinite(km)&&Double.isFinite(points)&&points>=1&&points<=100&&km/points>=0.05&&km/points<=30)
            blocks.add(new Block(km,points,weight));
        while(blocks.size()>40)blocks.remove(0);
    }
    public List<Block> history(){return new ArrayList<>(blocks);}
    public void clearHistory(){blocks.clear();discardPartial();reason="等待连续采样";}
    public void restorePartial(double km, double points, int interval) {
        if (interval == intervalPoints && points > 0 && points < interval && Double.isFinite(km)
                && km / points >= 0.05 && km / points <= 30) {
            confirmedKm = carryKm = km;
            confirmedPoints = carryPoints = points;
        }
    }
    public double confirmedKm() { return confirmedKm; }
    public double confirmedPoints() { return confirmedPoints; }
    private void discardPartial() {
        confirmedKm = confirmedPoints = 0;
        breakContinuity();
    }
    public void breakContinuity(){
        carryKm = confirmedKm;
        carryPoints = confirmedPoints;
        previousTime=-1;anchored=false;candidateSoc=Double.NaN;candidateCount=0;}
    private void anchor(double soc,double trip){anchorSoc=stableSoc=soc;anchorTrip=stableTrip=trip;anchored=true;candidateSoc=Double.NaN;candidateCount=0;}
    public boolean sample(long time,double soc,double trip){
        if(!Double.isFinite(soc)||!Double.isFinite(trip)||soc<0||soc>100||trip<0){breakContinuity();reason="车辆数据无效";return false;}
        if(previousTime<0){anchor(soc,trip);previousTime=time;previousSoc=soc;previousTrip=trip;reason="积累电量下降区间";return false;}
        long dt=time-previousTime;double distance=trip-previousTrip,change=soc-previousSoc;
        boolean gap=dt<=0||dt>5000;
        boolean reset=distance<0||distance>dt/3600000.0*250+0.15;
        boolean jump=change>0.05||change< -1.1;
        previousTime=time;previousTrip=trip;previousSoc=soc;
        if(gap||reset||jump){carryKm=confirmedKm;carryPoints=confirmedPoints;anchor(soc,trip);reason=gap?"采样中断，重新积累":reset?"里程变化异常，重新积累":change>0?"电量上升，重新积累":"电量跳变，重新积累";return false;}
        if(!anchored)anchor(soc,trip);
        double points = carryPoints + anchorSoc - soc;
        double km = carryKm + trip - anchorTrip;
        reason="积累电量下降区间";
        if (points <= carryPoints) {
            candidateCount=0;
            candidateSoc=Double.NaN;
            return false;
        }
        // Only stable readings may be carried into a different trip.
        if(!Double.isFinite(candidateSoc)||Math.abs(candidateSoc-soc)>0.05){
            candidateSoc=soc;candidateCount=1;return false;
        }
        if(++candidateCount<3)return false;
        // A parked discharge is a real cost but not a driving efficiency sample.
        if (candidateCount == 3) {
            if (trip == stableTrip) {
                anchorSoc -= stableSoc - soc;
                stableSoc = soc;
                return false;
            }
            stableTrip = trip;
            stableSoc = soc;
        }
        double efficiency=km/points;
        if (points < intervalPoints) {
            if (efficiency >= 0.05 && efficiency <= 30) {
                confirmedKm = km;
                confirmedPoints = points;
            }
            return false;
        }
        carryKm = carryPoints = confirmedKm = confirmedPoints = 0;
        if(km>=0&&efficiency>=0.05&&efficiency<=30){
            double baseline = efficiency();
            boolean slowStart = trip <= 3 && efficiency < baseline * 0.65;
            restore(km, points, slowStart ? 0.25 : 1);
            anchor(soc,trip);reason="已更新实测效率";return true;
        }
        // An all-stationary discharge must not extend forever into a future driving block.
        anchor(soc,trip);reason="区间里程不足，重新积累";return false;
    }
    private double aggregate(double weightLimit) {
        double km = 0, points = 0;
        for (int i = blocks.size() - 1; i >= 0 && weightLimit > 0; i--) {
            Block block = blocks.get(i);
            double w = Math.min(weightLimit, block.weight);
            km += block.km * w;
            points += block.points * w;
            weightLimit -= w;
        }
        return points > 0 ? km / points : Double.NaN;
    }
    public double efficiency() {
        return aggregate(3) * 0.6 + aggregate(40) * 0.4;
    }
    public double estimate(double soc,double reserve){double e=efficiency();return Double.isFinite(e)&&Double.isFinite(soc)&&soc>=0&&soc<=100&&reserve>=0&&reserve<=100?Math.max(0,soc-reserve)*e:Double.NaN;}
    public double learnedPoints(){double n=0;for(Block b:blocks)n+=b.points;return n;}
    public double progress(){return carryPoints + (anchored ? Math.max(0,anchorSoc-previousSoc) : 0);}
}
