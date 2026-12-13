package dev.encore.bydspeed;
import android.app.*;
import android.content.*;
import android.os.*;
import java.io.*;
import java.util.concurrent.*;
import org.json.*;
public final class RangeService extends Service {
 public static final String STOP="stop";
 private final Handler main=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final IBinder binder=new LocalBinder();
 private final RangeEstimator model=new RangeEstimator();
 private final TripConsumption consumption=new TripConsumption();
 private SessionLog log;
 private volatile DiagnosticRunner runner;
 private volatile boolean active;
 private volatile int generation;
 private long lastFrame=-1,lastSample=-1;
 private double soc=Double.NaN,trip=Double.NaN,range=Double.NaN;
 private String status="未连接",error="";
 private RangeOverlay overlay;private boolean uiVisible,overlayRequested;
 private double shown=Double.NaN;private long shownAt;private int shownReserve=-1;
 private final Runnable overlayTick=new Runnable(){public void run(){updateDisplay();updateOverlay();main.postDelayed(this,1000);}};
 public final class LocalBinder extends Binder{public RangeService get(){return RangeService.this;}}
 public static final class Snapshot{
  public boolean active,fresh;public double soc,trip,range,estimate,displayEstimate,efficiency,progress,learnedPoints;
  public double tripConsumption,batteryCapacityKwh;public int reserve,blocks,intervalPoints;public String status,learning,error;
 }
 public IBinder onBind(Intent i){return binder;}
 private SharedPreferences prefs(){return getSharedPreferences("range",MODE_PRIVATE);}
 public void onCreate(){super.onCreate();
  applyLearningSettings();
  try{JSONArray a=new JSONArray(prefs().getString("history","[]"));for(int i=0;i<a.length();i++){JSONObject b=a.getJSONObject(i);model.restore(b.getDouble("km"),b.getDouble("points"));}}catch(Exception e){error="历史数据无法读取："+e.getMessage();}
  try{log=new SessionLog(getFilesDir());write("APP_START Android="+Build.VERSION.RELEASE+" model="+Build.MODEL);}catch(Exception e){error="日志初始化失败："+e.getMessage();}
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("sampling","续航采样",NotificationManager.IMPORTANCE_LOW));
  overlay=new RangeOverlay(this);main.post(overlayTick);
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&STOP.equals(i.getAction())){stopSampling();return START_NOT_STICKY;}
  startForeground(1,notification());
  if(i==null||"boot".equals(i.getAction()))overlayRequested=true;
  if(i!=null&&"open".equals(i.getAction())){uiVisible=true;overlayRequested=false;overlay.hide();}
  if(!active){active=true;status="正在连接";int token=++generation;String host=prefs().getString("host","127.0.0.1");int port=prefs().getInt("port",5555);worker.execute(()->connectLoop(token,host,port));}
  return START_STICKY;
 }
 private Notification notification(){
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,RangeService.class).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  return new Notification.Builder(this,"sampling").setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("续航估算").setContentText("正在采集车辆数据").setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"停止",stop).build()).build();
 }
 private void connectLoop(int token,String host,int port){
  while(active&&token==generation){
   DiagnosticRunner task=new DiagnosticRunner();runner=task;if(!active||token!=generation){task.close();break;}
   try{task.run(getFilesDir(),getApplicationInfo().sourceDir,host,port,line->{write(line);main.post(()->{if(active&&token==generation)handle(line);});});}
   catch(Throwable e){write("CONNECTION_ERROR "+e);String message=e.toString();main.post(()->{if(active&&token==generation)error=message;});}
   finally{task.close();if(runner==task)runner=null;}
   main.post(()->{if(active&&token==generation){model.breakContinuity();consumption.breakContinuity();clear();status="连接中断，5 秒后重试";}});
   if(!active||token!=generation)break;
   try{Thread.sleep(5000);}catch(InterruptedException e){Thread.currentThread().interrupt();break;}
  }
 }
 private void handle(String line){
  if(!line.startsWith("BYDRANGE ")){if(line.startsWith("ADB "))status=line.substring(4);return;}
  try{
   JSONObject e=new JSONObject(line.substring(9));long now=SystemClock.elapsedRealtime(),time=e.getLong("elapsedMs");
   if(now-time>5000||now<time||e.getLong("durationMs")>3000||time<=lastFrame){model.breakContinuity();consumption.breakContinuity();clear();status="数据已过期";return;}
   lastFrame=time;soc=e.optDouble("soc",Double.NaN);trip=e.optDouble("trip",Double.NaN);range=e.optDouble("range",Double.NaN);
   boolean learned=model.sample(time,soc,trip);consumption.sample(time,soc,trip);
   if(Double.isFinite(soc)&&Double.isFinite(trip)){lastSample=now;status="正在采样";error="";}
   else{lastSample=-1;status="车辆数据不可用";error=e.optString("socError")+" "+e.optString("tripError");}
   if(learned)saveHistory();
   write("ESTIMATE soc="+soc+" trip="+trip+" rawKm="+model.estimate(soc,reserve())+" kmPerPoint="+model.efficiency()+" blocks="+model.history().size()+" reason="+model.reason);
  }catch(Exception e){model.breakContinuity();consumption.breakContinuity();clear();status="数据解析失败";error=e.toString();write(error);}
 }
 private void saveHistory(){try{JSONArray a=new JSONArray();for(RangeEstimator.Block b:model.history()){JSONObject o=new JSONObject();o.put("km",b.km);o.put("points",b.points);a.put(o);}prefs().edit().putString("history",a.toString()).apply();}catch(Exception e){error="保存学习结果失败："+e;}}
 private void clear(){lastFrame=-1;lastSample=-1;soc=trip=range=Double.NaN;}
 public int reserve(){return prefs().getInt("reserve",5);}
 public void applyLearningSettings(){model.setIntervalPoints(Math.max(1,Math.min(10,prefs().getInt("intervalPoints",5))));}
 public Snapshot snapshot(){
  Snapshot s=new Snapshot();s.intervalPoints=model.intervalPoints();s.active=active;s.fresh=active&&lastSample>=0&&SystemClock.elapsedRealtime()-lastSample<=5000;
  s.soc=s.fresh?soc:Double.NaN;s.trip=s.fresh?trip:Double.NaN;s.range=s.fresh?range:Double.NaN;s.reserve=reserve();s.efficiency=model.efficiency();s.estimate=s.fresh?model.estimate(soc,s.reserve):Double.NaN;
  try{s.batteryCapacityKwh=Double.parseDouble(prefs().getString("batteryCapacityKwh","0"));}catch(NumberFormatException ignored){s.batteryCapacityKwh=0;}
  s.tripConsumption=s.fresh?consumption.consumption(s.batteryCapacityKwh):Double.NaN;
  s.displayEstimate=s.fresh?shown:Double.NaN;s.progress=model.progress();s.learnedPoints=model.learnedPoints();s.blocks=model.history().size();s.learning=model.reason;s.error=error;s.status=active&&lastSample>=0&&!s.fresh?"数据已过期":status;return s;
 }
 private void updateDisplay(){long now=SystemClock.elapsedRealtime();double raw=active&&lastSample>=0&&now-lastSample<=5000?model.estimate(soc,reserve()):Double.NaN;
  if(!Double.isFinite(raw))shown=Double.NaN;else if(!Double.isFinite(shown)||shownReserve!=reserve()||soc<=reserve())shown=raw;else shown+=(raw-shown)*(1-Math.exp(-(now-shownAt)/60000.0));shownAt=now;shownReserve=reserve();}
 public void setUiVisible(boolean visible,boolean showAfterLeave){uiVisible=visible;if(visible)overlayRequested=false;else if(showAfterLeave)overlayRequested=true;updateOverlay();}
 private void updateOverlay(){
  if(!active||uiVisible||!overlayRequested||!prefs().getBoolean("overlay",true)||!android.provider.Settings.canDrawOverlays(this)||getSystemService(KeyguardManager.class).isKeyguardLocked()){overlay.hide();return;}
  Snapshot s=snapshot();String display=Double.isFinite(s.displayEstimate)?String.format(java.util.Locale.ROOT,"%.0f km",s.displayEstimate):s.fresh&&s.blocks==0?"学习中":"—";
  try{overlay.show(display,s.reserve);}catch(RuntimeException e){error="悬浮窗显示失败："+e.getMessage();write(error);}
 }
 public void stopSampling(){active=false;++generation;if(runner!=null)runner.close();model.breakContinuity();consumption.breakContinuity();clear();shown=Double.NaN;overlayRequested=false;overlay.hide();status="已停止";write("USER_STOP");stopForeground(true);stopSelf();}
 public void resetHistory(){prefs().edit().remove("history").apply();model.clearHistory();write("HISTORY_RESET");}
 public void export(OutputStream out)throws IOException{if(log==null)throw new IOException("日志不可用");log.export(out);}
 private void write(String s){try{if(log!=null)log.append(s);}catch(IOException e){main.post(()->error="日志写入失败："+e.getMessage());}}
 public void onDestroy(){active=false;++generation;if(runner!=null)runner.close();overlay.hide();main.removeCallbacksAndMessages(null);worker.execute(()->{try{if(log!=null)log.close();}catch(IOException ignored){}});worker.shutdown();super.onDestroy();}
}
