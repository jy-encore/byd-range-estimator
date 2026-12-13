package dev.encore.bydspeed;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** A small draggable window; all methods are called on the service main thread. */
final class RangeOverlay {
 private final Context context;private final WindowManager manager;
 private LinearLayout root;private TextView value,footer;
 private WindowManager.LayoutParams params;
 RangeOverlay(Context c){context=c;manager=c.getSystemService(WindowManager.class);}
 private int dp(int x){return Math.round(x*context.getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size,int color){TextView v=new TextView(context);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;}
 void show(String display,int reserve){
  if(root==null){
   root=new LinearLayout(context);root.setOrientation(1);root.setPadding(dp(16),dp(10),dp(16),dp(10));
   GradientDrawable bg=new GradientDrawable();bg.setColor(0xf5123d42);bg.setCornerRadius(dp(16));root.setBackground(bg);
   root.addView(text("预计可行驶",15,0xffc3ded9));value=text(display,30,0xffffffff);value.setTypeface(null,Typeface.BOLD);root.addView(value);
   footer=text("",12,0xffc3ded9);root.addView(footer);
   params=new WindowManager.LayoutParams(dp(184),WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);params.gravity=Gravity.TOP|Gravity.LEFT;
   SharedPreferences p=context.getSharedPreferences("range",0);params.x=p.getInt("overlayX",dp(24));params.y=p.getInt("overlayY",dp(110));clamp();
   root.setOnTouchListener(new View.OnTouchListener(){float x,y;int px,py;boolean dragged;
    public boolean onTouch(View v,android.view.MotionEvent e){
     if(e.getAction()==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();px=params.x;py=params.y;dragged=false;return true;}
     if(e.getAction()==MotionEvent.ACTION_MOVE){float dx=e.getRawX()-x,dy=e.getRawY()-y;if(Math.abs(dx)+Math.abs(dy)>dp(8))dragged=true;
      if(dragged){params.x=px+(int)dx;params.y=py+(int)dy;clamp();try{manager.updateViewLayout(root,params);}catch(RuntimeException ignored){}}return true;}
     if(e.getAction()==MotionEvent.ACTION_UP){if(dragged)context.getSharedPreferences("range",0).edit().putInt("overlayX",params.x).putInt("overlayY",params.y).apply();
      else{try{context.startActivity(new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP));}catch(RuntimeException ignored){}}return true;}
     return true;
    }
   });
   try{manager.addView(root,params);}catch(RuntimeException e){root=null;throw e;}
  }
  value.setText(display);footer.setText("至剩余电量 "+reserve+"%");
 }
 private void clamp(){android.util.DisplayMetrics d=new android.util.DisplayMetrics();manager.getDefaultDisplay().getMetrics(d);params.x=Math.max(0,Math.min(params.x,d.widthPixels-dp(184)));params.y=Math.max(0,Math.min(params.y,d.heightPixels-dp(140)));}
 void hide(){if(root!=null){try{manager.removeView(root);}catch(RuntimeException ignored){}root=null;}}
}
