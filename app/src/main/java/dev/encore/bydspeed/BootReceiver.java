package dev.encore.bydspeed;
import android.content.*;
import android.util.Log;

public final class BootReceiver extends BroadcastReceiver {
 public void onReceive(Context context,Intent intent){
  String action=intent.getAction();
  if(!Intent.ACTION_BOOT_COMPLETED.equals(action)&&!Intent.ACTION_MY_PACKAGE_REPLACED.equals(action))return;
  if(!context.getSharedPreferences("range",Context.MODE_PRIVATE).getBoolean("boot",true))return;
  try{context.startForegroundService(new Intent(context,RangeService.class).setAction("boot"));}
  catch(RuntimeException e){Log.e("BYDRange","Boot start failed",e);}
 }
}
