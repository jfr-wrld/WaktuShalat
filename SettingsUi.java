package id.waktu.lokal;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

final class SettingsUi {
 static int dp(Context c,int n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
 static boolean night(Context c){return (c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}
 static int ink(Context c){return night(c)?0xfff1f6f5:0xff152320;}
 static int muted(Context c){return night(c)?0xffb3c3c0:0xff50635e;}
 static int accent(Context c){return night(c)?0xff8ae0ca:0xff006457;}
 static int surface(Context c){return night(c)?0xff253330:0xffe8efec;}
 static LinearLayout page(Activity a){
  ScrollView scroll=new ScrollView(a);
  scroll.setBackgroundColor(night(a)?0xff101614:0xfffafcfb);
  scroll.setFillViewport(true);
  LinearLayout root=new LinearLayout(a);
  root.setOrientation(LinearLayout.VERTICAL);
  scroll.addView(root);
  int side=dp(a,20);
  root.setPadding(side,dp(a,48),side,dp(a,40));
  scroll.setOnApplyWindowInsetsListener((v,insets)->{
   android.graphics.Insets safe=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   int pad=Math.max(side,(v.getWidth()-dp(a,520))/2);
   root.setPadding(pad+safe.left,safe.top+side,pad+safe.right,safe.bottom+side);
   return insets;
  });
  a.setContentView(scroll);
  WindowInsetsController controller=a.getWindow().getInsetsController();
  int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
  if(controller!=null)controller.setSystemBarsAppearance(night(a)?0:flags,flags);
  return root;
 }
 static void button(Button b,boolean primary){
  Context c=b.getContext();
  b.setAllCaps(false);
  b.setTextSize(15);
  b.setMinHeight(dp(c,48));
  b.setMinimumHeight(dp(c,48));
  b.setPadding(dp(c,12),dp(c,10),dp(c,10),dp(c,10));
  b.setStateListAnimator(null);
  b.setElevation(0);
  b.setTextColor(primary?(night(c)?0xff07312a:0xffffffff):accent(c));
  GradientDrawable fill=new GradientDrawable();
  fill.setColor(primary?accent(c):surface(c));
  fill.setCornerRadius(dp(c,13));
  b.setBackgroundTintList(null);
  b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33639e92),fill,null));
  LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
  params.setMargins(0,dp(c,8),0,dp(c,4));
  b.setLayoutParams(params);
 }
 static Switch toggle(Context c,String title){
  Switch sw=new Switch(c);
  sw.setText(title);
  sw.setTextSize(16);
  sw.setTextColor(ink(c));
  sw.setMinHeight(dp(c,56));
  sw.setSwitchPadding(dp(c,16));
  sw.setThumbTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{accent(c),0xff879490}));
  sw.setTrackTintList(ColorStateList.valueOf(night(c)?0xff4a635e:0xffbdceca));
  return sw;
 }
 static LinearLayout section(LinearLayout root,String title,boolean expanded){
  Context c=root.getContext();
  View divider=new View(c);
  divider.setBackgroundColor(night(c)?0xff35433f:0xffdce4e0);
  root.addView(divider,new LinearLayout.LayoutParams(-1,dp(c,1)));
  TextView header=new TextView(c);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setMinHeight(dp(c,60));
  header.setTextSize(17);
  header.setTextColor(ink(c));
  header.setFocusable(true);
  header.setAccessibilityHeading(true);
  android.util.TypedValue selectable=new android.util.TypedValue();
  c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,selectable,true);
  header.setBackgroundResource(selectable.resourceId);
  root.addView(header);
  LinearLayout content=new LinearLayout(c);
  content.setOrientation(LinearLayout.VERTICAL);
  content.setPadding(0,0,0,dp(c,18));
  root.addView(content);
  Runnable sync=()->{
   boolean open=content.getVisibility()==View.VISIBLE;
   header.setText(title);
   header.setStateDescription(open?"Terbuka":"Tertutup");
   Drawable arrow=c.getDrawable(open?android.R.drawable.arrow_up_float:android.R.drawable.arrow_down_float);
   if(arrow!=null)arrow.mutate().setTint(muted(c));
   header.setCompoundDrawablesRelativeWithIntrinsicBounds(null,null,arrow,null);
  };
  content.setVisibility(expanded?View.VISIBLE:View.GONE);
  sync.run();
  header.setOnClickListener(v->{content.setVisibility(content.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);sync.run();});
  return content;
 }
}
