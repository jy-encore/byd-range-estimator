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
 private LinearLayout root;
 private WindowManager.LayoutParams params;
 private final java.util.List<TextView> rows = new java.util.ArrayList<>();
 RangeOverlay(Context c){context=c;manager=c.getSystemService(WindowManager.class);}
 private int dp(int x){return Math.round(x*context.getResources().getDisplayMetrics().density);}
 private TextView text(String label,int size){
  TextView view = new TextView(context);
  view.setText(label);
  view.setTextSize(size);
  view.setTextColor(0xffffffff);
  view.setShadowLayer(dp(3),0,1,0xff091320);
  view.setSingleLine();
  view.setAutoSizeTextTypeUniformWithConfiguration(11,size,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  root.addView(view,new LinearLayout.LayoutParams(-1,dp(size+9)));
  return view;
 }
 void show(RangeService.Snapshot snapshot){
  SharedPreferences p=context.getSharedPreferences("range",0);
  OverlayFields fields = OverlayFields.INSTANCE;
  java.util.List<Integer> ids = fields.indices(p.getInt("fields",OverlayFields.DEFAULT));
  java.util.List<String> values = fields.format(RangeUiState.Companion.from(snapshot));
  if(root==null){
   rows.clear();
   root=new LinearLayout(context);
   root.setOrientation(LinearLayout.VERTICAL);
   root.setPadding(dp(14),dp(10),dp(14),dp(10));
   String palette=p.getString("palette",p.getBoolean("dynamic",false)?"dynamic":"blue");
   GradientDrawable bg=new GradientDrawable();
   bg.setColor(OverlayStyleKt.overlayColor(context,palette,p.getInt("transparency",20)));
   bg.setCornerRadius(dp(16));
   root.setBackground(bg);
   text(fields.getNames().get(ids.get(0)),15);
   for(int i=0;i<ids.size();i++){
    TextView row=text("",i==0?28:15);
    if(i==0)row.setTypeface(null,Typeface.BOLD);
    rows.add(row);
   }
   params=new WindowManager.LayoutParams(dp(ids.size()==1?184:224),WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
    PixelFormat.TRANSLUCENT);
   params.gravity=Gravity.TOP|Gravity.LEFT;
   params.x=p.getInt("overlayX",dp(24));params.y=p.getInt("overlayY",dp(110));
   clamp();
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
  for(int i=0;i<ids.size();i++){
   int id=ids.get(i);
   rows.get(i).setText((i==0?"":fields.getNames().get(id)+"   ")+values.get(id));
  }
 }
 private void clamp(){
  android.util.DisplayMetrics d=new android.util.DisplayMetrics();
  manager.getDefaultDisplay().getMetrics(d);
  params.width=Math.min(params.width,d.widthPixels);
  int height=dp(81+24*(rows.size()-1));
  params.x=Math.max(0,Math.min(params.x,d.widthPixels-params.width));
  params.y=Math.max(0,Math.min(params.y,d.heightPixels-height));
 }
 void hide(){if(root!=null){try{manager.removeView(root);}catch(RuntimeException ignored){}root=null;}}
}
