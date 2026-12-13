package dev.encore.bydspeed;

import java.util.*;

/** SOC is in percentage points; observations are continuous, non-overlapping discharge blocks. */
public final class RangeEstimator {
    public static final class Block {
        public final double km, points;
        public Block(double km,double points){this.km=km;this.points=points;}
    }
    private final List<Block> blocks=new ArrayList<>();
    private long previousTime=-1;
    private double previousSoc,previousTrip,anchorSoc,anchorTrip;
    private boolean anchored;
    private double candidateSoc=Double.NaN;
    private int candidateCount;
    private int intervalPoints=5;
    public void setIntervalPoints(int points){
        if(points<1||points>10)throw new IllegalArgumentException("Interval must be 1–10");
        if(intervalPoints!=points){intervalPoints=points;breakContinuity();reason="学习区间已调整，重新积累";}
    }
    public int intervalPoints(){return intervalPoints;}
    public String reason="等待连续采样";
    public void restore(double km,double points){
        if(Double.isFinite(km)&&Double.isFinite(points)&&points>=1&&points<=100&&km/points>=0.05&&km/points<=30)
            blocks.add(new Block(km,points));
        while(blocks.size()>40)blocks.remove(0);
    }
    public List<Block> history(){return new ArrayList<>(blocks);}
    public void clearHistory(){blocks.clear();breakContinuity();reason="等待连续采样";}
    public void breakContinuity(){previousTime=-1;anchored=false;candidateSoc=Double.NaN;candidateCount=0;}
    private void anchor(double soc,double trip){anchorSoc=soc;anchorTrip=trip;anchored=true;candidateSoc=Double.NaN;candidateCount=0;}
    public boolean sample(long time,double soc,double trip){
        if(!Double.isFinite(soc)||!Double.isFinite(trip)||soc<0||soc>100||trip<0){breakContinuity();reason="车辆数据无效";return false;}
        if(previousTime<0){anchor(soc,trip);previousTime=time;previousSoc=soc;previousTrip=trip;reason="积累电量下降区间";return false;}
        long dt=time-previousTime;double distance=trip-previousTrip,change=soc-previousSoc;
        boolean gap=dt<=0||dt>5000;
        boolean reset=distance<0||distance>dt/3600000.0*250+0.15;
        boolean jump=change>0.05||change< -1.1;
        previousTime=time;previousTrip=trip;previousSoc=soc;
        if(gap||reset||jump){anchor(soc,trip);reason=gap?"采样中断，重新积累":reset?"里程变化异常，重新积累":change>0?"电量上升，重新积累":"电量跳变，重新积累";return false;}
        if(!anchored)anchor(soc,trip);
        double points=anchorSoc-soc;
        if(points<intervalPoints){reason="积累电量下降区间";candidateCount=0;candidateSoc=Double.NaN;return false;}
        // Confirm the endpoint for three cycles to avoid learning from a one-frame SOC glitch.
        if(!Double.isFinite(candidateSoc)||Math.abs(candidateSoc-soc)>0.05){candidateSoc=soc;candidateCount=1;return false;}
        if(++candidateCount<3)return false;
        double km=trip-anchorTrip,efficiency=km/points;
        if(km>=0&&efficiency>=0.05&&efficiency<=30){
            blocks.add(new Block(km,points));while(blocks.size()>40)blocks.remove(0);
            anchor(soc,trip);reason="已更新实测效率";return true;
        }
        // An all-stationary discharge must not extend forever into a future driving block.
        anchor(soc,trip);reason="区间里程不足，重新积累";return false;
    }
    private double aggregate(int from){double km=0,points=0;for(int i=from;i<blocks.size();i++){km+=blocks.get(i).km;points+=blocks.get(i).points;}return points>0?km/points:Double.NaN;}
    public double efficiency(){
        if(blocks.isEmpty())return Double.NaN;
        double recent=aggregate(Math.max(0,blocks.size()-3)),history=aggregate(0);
        return recent*0.6+history*0.4;
    }
    public double estimate(double soc,double reserve){double e=efficiency();return Double.isFinite(e)&&Double.isFinite(soc)&&soc>=0&&soc<=100&&reserve>=0&&reserve<=100?Math.max(0,soc-reserve)*e:Double.NaN;}
    public double learnedPoints(){double n=0;for(Block b:blocks)n+=b.points;return n;}
    public double progress(){return anchored?Math.max(0,anchorSoc-previousSoc):0;}
}
