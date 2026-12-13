package dev.encore.bydspeed;
import android.content.Context;
import android.os.*;
import java.util.*;
import org.json.JSONObject;
public final class VehicleProbe {
 private static Context context;
 private static final Map<String,Object> devices=new HashMap<>();
 private static volatile long progress=SystemClock.elapsedRealtime();
 private static long cycle;
 public static void main(String[] args){
  Looper.prepareMainLooper();Handler handler=new Handler(Looper.getMainLooper());
  Thread life=new Thread(()->{try{while(System.in.read()!=-1){}}catch(Exception ignored){}System.exit(0);});life.setDaemon(true);life.start();
  Thread watchdog=new Thread(()->{for(;;){try{Thread.sleep(1000);}catch(Exception ignored){}if(SystemClock.elapsedRealtime()-progress>20000)System.exit(3);}});watchdog.setDaemon(true);watchdog.start();
  handler.post(new Runnable(){public void run(){
   progress=SystemClock.elapsedRealtime();long began=progress;JSONObject f=new JSONObject();
   try{
    f.put("cycle",++cycle);
    read(f,"soc",100,()->{Object d=device("statistic.BYDAutoStatisticDevice");return d.getClass().getMethod("getSOCBatteryPercentage").invoke(d);});
    read(f,"range",2000,()->{Object d=device("statistic.BYDAutoStatisticDevice");return d.getClass().getMethod("getElecDrivingRangeValue").invoke(d);});
    read(f,"trip",10000,()->{Object d=device("BYDAutoDeviceManager");return d.getClass().getMethod("getDouble",int.class,int.class).invoke(d,1007,1246801948);});
    f.put("elapsedMs",SystemClock.elapsedRealtime());f.put("durationMs",SystemClock.elapsedRealtime()-began);f.put("wallTimeMs",System.currentTimeMillis());
    System.out.println("BYDRANGE "+f);System.out.flush();
   }catch(Exception ignored){}
   progress=SystemClock.elapsedRealtime();handler.postDelayed(this,1000);
  }});Looper.loop();
 }
 interface Getter{Object get()throws Exception;}
 private static void read(JSONObject f,String key,double max,Getter getter)throws Exception{
  try{Object raw=getter.get();double value=((Number)raw).doubleValue();f.put(key+"Raw",String.valueOf(raw));
   if(!Double.isFinite(value)||value<0||value>max||value==65535||value==1048575)throw new IllegalArgumentException("无效返回值 "+raw);
   f.put(key,value);
  }catch(Throwable e){Throwable cause=e.getCause()!=null?e.getCause():e;f.put(key,JSONObject.NULL);f.put(key+"Error",cause.toString());}
 }
 private static Object device(String name)throws Exception{
  if(devices.containsKey(name))return devices.get(name);
  if(context==null){Class<?> at=Class.forName("android.app.ActivityThread");Object thread=at.getMethod("systemMain").invoke(null);context=(Context)at.getMethod("getSystemContext").invoke(thread);}
  Class<?> cls=Class.forName("android.hardware.bydauto."+name);Object instance=cls.getMethod("getInstance",Context.class).invoke(null,context);
  if(instance==null)throw new IllegalStateException("SDK 工厂返回 null");devices.put(name,instance);return instance;
 }
}
