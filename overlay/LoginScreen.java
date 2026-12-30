package com.fatihkoc.testersqajournal;

import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.text.method.HideReturnsTransformationMethod;
import android.view.*;
import android.widget.*;

/** PlayTest's white/lavender login layout with actual isolated Firebase identity. */
final class LoginScreen {
    private static final int INK=0xff17163a,GRAY=0xff6a687c,PURPLE=0xff4321d9,LAV=0xffeeeafe,LINE=0xffd7d2ea,WHITE=0xffffffff;
    private final MainActivity a;private final CloudLogin cloud;
    private LinearLayout body;private boolean busy;private float scale=1f;
    LoginScreen(MainActivity a,CloudLogin cloud){this.a=a;this.cloud=cloud;}
    private int d(int n){return a.dp(n);}private int u(float n){return Math.round(d(100)*n*scale/100f);}private String q(String tr,String en){return a.q(tr,en);}
    private GradientDrawable bg(int col,int radius,int stroke){return stroke==0?a.bg(col,radius):a.outline(col,radius,stroke);}
    private GradientDrawable gradient(int radius){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff7853fb,0xff5328ef,0xff3d16db});g.setCornerRadius(u(radius));return g;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:u(w),h<0?h:u(h));}
    private void gap(int h){body.addView(new View(a),lp(-1,h));}
    private TextView label(String text,int size,int ink,boolean bold,boolean center){TextView x=new TextView(a);x.setText(text);x.setTextSize(size*scale);x.setTextColor(ink);x.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));x.setIncludeFontPadding(false);if(center)x.setGravity(Gravity.CENTER);return x;}
    private void text(String s,int size,int ink,boolean bold,boolean center,int bottom){TextView x=label(s,size,ink,bold,center);LinearLayout.LayoutParams z=lp(-1,-2);z.bottomMargin=u(bottom);body.addView(x,z);}
    private void click(View x,Runnable run){x.setFocusable(true);x.setClickable(true);x.setOnClickListener(v->{if(!busy)run.run();});}
    private TextView control(String title,int size,int ink,int fill,int edge,int radius,int height,Runnable go){TextView x=label(title,size,ink,true,true);x.setGravity(Gravity.CENTER);x.setMinHeight(u(height));x.setPadding(d(8),0,d(8),0);x.setBackground(bg(fill,radius,edge));body.addView(x,lp(-1,height));click(x,go);return x;}
    private void layout(){
        a.base("login");int w=a.getResources().getDisplayMetrics().widthPixels*160/a.getResources().getDisplayMetrics().densityDpi;scale=Math.min(1.20f,Math.max(.95f,w/360f));
        a.page.setBackgroundColor(WHITE);a.page.setPadding(0,0,0,u(8));a.page.setClipChildren(false);a.page.setClipToPadding(false);a.getWindow().setStatusBarColor(WHITE);a.getWindow().setNavigationBarColor(WHITE);
        body=a.vertical();body.setGravity(Gravity.CENTER_HORIZONTAL);body.setClipChildren(false);body.setClipToPadding(false);int width=Math.min(d(520),a.getResources().getDisplayMetrics().widthPixels-u(32));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(width,-2);bp.gravity=Gravity.CENTER_HORIZONTAL;a.page.addView(body,bp);
    }
    private class WaveView extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);WaveView(){super(a);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();
            Path l=new Path();l.moveTo(0,h*.18f);l.cubicTo(w*.13f,h*.12f,w*.22f,h*.57f,w*.40f,h*.71f);l.cubicTo(w*.50f,h*.80f,w*.52f,h*.74f,w*.60f,h*.61f);l.cubicTo(w*.50f,h*.91f,w*.37f,h*.97f,w*.22f,h*.72f);l.cubicTo(w*.10f,h*.52f,w*.04f,h*.46f,0,h*.49f);l.close();
            p.setShader(new LinearGradient(0,0,w*.47f,h*.84f,new int[]{0xffc4aaff,0xffded1fc,0x16f3eafa},null,Shader.TileMode.CLAMP));c.drawPath(l,p);
            Path l2=new Path();l2.moveTo(0,h*.29f);l2.cubicTo(w*.16f,h*.24f,w*.25f,h*.73f,w*.42f,h*.74f);l2.cubicTo(w*.29f,h*.82f,w*.11f,h*.45f,0,h*.49f);l2.close();p.setShader(new LinearGradient(0,h*.22f,w*.45f,h*.79f,0xffb39cf7,0x20e0d5ff,Shader.TileMode.CLAMP));c.drawPath(l2,p);
            Path r=new Path();r.moveTo(w,h*.23f);r.cubicTo(w*.87f,h*.16f,w*.75f,h*.47f,w*.57f,h*.67f);r.cubicTo(w*.44f,h*.82f,w*.46f,h*.78f,w*.37f,h*.74f);r.cubicTo(w*.56f,h*.98f,w*.73f,h*.69f,w*.83f,h*.58f);r.cubicTo(w*.90f,h*.51f,w*.94f,h*.55f,w,h*.65f);r.close();p.setShader(new LinearGradient(w,0,w*.50f,h*.85f,new int[]{0xffbcf0fb,0xffd3f5fe,0x08edfaff},null,Shader.TileMode.CLAMP));c.drawPath(r,p);
            Path r2=new Path();r2.moveTo(w,h*.55f);r2.cubicTo(w*.86f,h*.31f,w*.75f,h*.58f,w*.61f,h*.72f);r2.cubicTo(w*.78f,h*.65f,w*.90f,h*.47f,w,h*.70f);r2.close();p.setShader(new LinearGradient(w,h*.45f,w*.57f,h*.83f,0xffa5e8f9,0x08dcf7fb,Shader.TileMode.CLAMP));c.drawPath(r2,p);p.setShader(null);
        }
    }
    private class Glyph extends View{
        private final int k;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);Glyph(int type){super(a);k=type;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c){c.save();c.translate(getWidth()/2f,getHeight()/2f);float s=getResources().getDisplayMetrics().density*scale;c.scale(s,s);p.setColor(0xff62577e);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.45f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
            if(k==0){c.drawRoundRect(-9,-6,9,6,1.7f,1.7f,p);Path path=new Path();path.moveTo(-8,-4);path.lineTo(0,2);path.lineTo(8,-4);c.drawPath(path,p);}
            else if(k==1){c.drawRoundRect(-7,-1,7,9,1.8f,1.8f,p);c.drawArc(-4.5f,-9,4.5f,2,180,180,false,p);c.drawLine(-4.5f,-4,-4.5f,-1,p);c.drawLine(4.5f,-4,4.5f,-1,p);}
            else if(k==2||k==3){Path x=new Path();x.moveTo(-9,0);x.cubicTo(-4,-7,4,-7,9,0);x.cubicTo(4,7,-4,7,-9,0);c.drawPath(x,p);c.drawCircle(0,0,2.4f,p);if(k==3)c.drawLine(-9,7,9,-7,p);}
            else if(k==4){p.setColor(Color.WHITE);c.drawLine(-7,0,7,0,p);c.drawLine(2,-5,7,0,p);c.drawLine(7,0,2,5,p);}
            c.restore();
        }
    }
    private void logo(){
        FrameLayout frame=new FrameLayout(a);frame.setClipChildren(false);int w=a.getResources().getDisplayMetrics().widthPixels;LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(w,u(145));fp.gravity=Gravity.CENTER_HORIZONTAL;body.addView(frame,fp);frame.addView(new WaveView(),new FrameLayout.LayoutParams(-1,-1));
        ImageView icon=new ImageView(a);icon.setImageResource(R.drawable.owner_neon_icon);icon.setContentDescription("Test Pro+");icon.setBackground(bg(0xff14151f,24,0));icon.setClipToOutline(true);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setElevation(u(7));FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(u(86),u(86),Gravity.TOP|Gravity.CENTER_HORIZONTAL);ip.topMargin=u(47);frame.addView(icon,ip);
    }
    private EditText edit(String hint,int type,int max){
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setBackground(bg(WHITE,11,LINE));body.addView(row,lp(-1,44));row.addView(new Glyph(0),lp(42,-1));EditText e=new EditText(a);e.setSingleLine(true);e.setTextColor(INK);e.setHintTextColor(0xff6e6389);e.setTextSize(17*scale);e.setHint(hint);e.setContentDescription(hint);e.setInputType(type);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setPadding(0,0,d(10),0);e.setBackgroundColor(Color.TRANSPARENT);row.addView(e,new LinearLayout.LayoutParams(0,-1,1));gap(13);return e;
    }
    private EditText password(String hint){
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setBackground(bg(WHITE,11,LINE));body.addView(row,lp(-1,44));row.addView(new Glyph(1),lp(42,-1));
        EditText e=new EditText(a);e.setSingleLine(true);e.setTextColor(INK);e.setHintTextColor(0xff6e6389);e.setTextSize(17*scale);e.setHint(hint);e.setContentDescription(hint);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);e.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));e.setTransformationMethod(PasswordTransformationMethod.getInstance());e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});e.setPadding(0,0,0,0);e.setBackgroundColor(Color.TRANSPARENT);row.addView(e,new LinearLayout.LayoutParams(0,-1,1));
        FrameLayout toggle=new FrameLayout(a);toggle.setContentDescription(q("Şifreyi göster","Show password"));toggle.addView(new Glyph(2),new FrameLayout.LayoutParams(-1,-1));row.addView(toggle,lp(46,-1));click(toggle,()->{boolean hidden=e.getTransformationMethod() instanceof PasswordTransformationMethod;e.setTransformationMethod(hidden?HideReturnsTransformationMethod.getInstance():PasswordTransformationMethod.getInstance());e.setSelection(e.length());toggle.removeAllViews();toggle.addView(new Glyph(hidden?3:2),new FrameLayout.LayoutParams(-1,-1));toggle.setContentDescription(hidden?q("Şifreyi gizle","Hide password"):q("Şifreyi göster","Show password"));});gap(13);return e;
    }
    private void languagePicker(String mode){
        int width=Math.min(d(520),a.getResources().getDisplayMetrics().widthPixels-u(32)),cell=Math.max(u(68),(width-u(44))/3),margin=(width-u(44)-cell)/2,index=AppLanguage.index();
        LinearLayout strip=new LinearLayout(a);strip.setGravity(Gravity.CENTER_VERTICAL);strip.setBackground(bg(0xfff0eafa,20,0));body.addView(strip,lp(-1,44));final float[] down={0,0};final boolean[] dragging={false};
        HorizontalScrollView scroll=new HorizontalScrollView(a){
            @Override public boolean dispatchTouchEvent(MotionEvent e){int action=e.getActionMasked();if(action==MotionEvent.ACTION_DOWN){down[0]=e.getX();down[1]=e.getY();dragging[0]=false;}if(action==MotionEvent.ACTION_MOVE){float dx=e.getX()-down[0],dy=e.getY()-down[1];if(Math.abs(dx)>d(14)&&Math.abs(dx)>Math.abs(dy)){dragging[0]=true;getParent().requestDisallowInterceptTouchEvent(true);}}if(action==MotionEvent.ACTION_UP&&dragging[0]){float dx=down[0]-e.getX();int step=Math.round(dx/cell);if(step==0&&Math.abs(dx)>d(18))step=dx>0?1:-1;int n=Math.max(0,Math.min(AppLanguage.CODES.length-1,index+step));MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();getParent().requestDisallowInterceptTouchEvent(false);dragging[0]=false;if(n!=index)post(()->{a.applyLanguage(AppLanguage.CODES[n]);show(mode);});else smoothScrollTo(index*cell,0);return true;}if(action==MotionEvent.ACTION_CANCEL){dragging[0]=false;getParent().requestDisallowInterceptTouchEvent(false);post(()->smoothScrollTo(index*cell,0));}return super.dispatchTouchEvent(e);}
        };TextView prev=label("‹",26,INK,false,true);strip.addView(prev,lp(22,-1));click(prev,()->{int n=Math.max(0,index-1);if(n!=index){a.applyLanguage(AppLanguage.CODES[n]);show(mode);}});
        scroll.setHorizontalScrollBarEnabled(false);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);scroll.setContentDescription(q("Dil seçmek için kaydırın","Swipe to choose language"));strip.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
        TextView next=label("›",26,INK,false,true);strip.addView(next,lp(22,-1));click(next,()->{int n=Math.min(AppLanguage.CODES.length-1,index+1);if(n!=index){a.applyLanguage(AppLanguage.CODES[n]);show(mode);}});
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(margin,u(3),margin,u(3));scroll.addView(row,new HorizontalScrollView.LayoutParams(-2,-1));
        for(int i=0;i<AppLanguage.CODES.length;i++){final int n=i;boolean selected=i==index;TextView chip=label(AppLanguage.NAMES[i],16,selected?PURPLE:INK,true,true);chip.setGravity(Gravity.CENTER);chip.setBackground(bg(selected?WHITE:0xfff0eafa,20,selected?0xffcbbaff:0));if(selected)chip.setElevation(u(2));chip.setSelected(selected);chip.setMaxLines(1);chip.setAutoSizeTextTypeUniformWithConfiguration(12,17,1,android.util.TypedValue.COMPLEX_UNIT_SP);chip.setPadding(u(2),0,u(2),0);row.addView(chip,new LinearLayout.LayoutParams(cell,-1));click(chip,()->{if(n!=index){a.applyLanguage(AppLanguage.CODES[n]);show(mode);}else scroll.smoothScrollTo(index*cell,0);});}scroll.post(()->scroll.scrollTo(index*cell,0));
    }
    private void message(String title,String content){if(!a.isFinishing()&&!a.isDestroyed())new AlertDialog.Builder(a).setTitle(title).setMessage(content).setPositiveButton(q("Tamam","OK"),null).show();}
    private void err(String code){
        String m;
        switch(code){
            case "cancel":return;
            case "no_account":m=q("Google hesabı bulunamadı. Telefonda Google hesabınla oturum aç veya e-posta ile giriş yap.","No Google account found. Sign into Google on your phone or use email.");break;
            case "config":m=q("Test Pro+ Firebase kimlik doğrulaması henüz yapılandırılmadı.","Test Pro+ Firebase authentication is not configured.");break;
            case "google_config":m=q("Bu Test Pro+ sürümü için Google OAuth istemcisi henüz yapılandırılmadı.","Google OAuth is not configured for this Test Pro+ build.");break;
            case "validation":m=q("E-postayı ve en az 8 karakterli şifreyi kontrol et.","Check the email and password of at least eight characters.");break;
            case "weak_password":m=q("Daha güçlü bir şifre seç.","Choose a stronger password.");break;
            case "collision":m=q("Bu e-posta ile hesap açılamadı. Giriş veya şifre yenilemeyi dene.","Could not create an account with this email. Try sign-in or password reset.");break;
            case "invalid":m=q("E-posta veya şifre doğrulanamadı.","Email or password could not be verified.");break;
            case "reset":m=q("Şifre yenileme isteği tamamlanamadı. Bağlantıyı ve e-postayı kontrol et.","Reset request could not be completed. Check connection and email.");break;
            case "verify":m=q("Oturum şu anda doğrulanamadı. Yerel QA kayıtların korunur; internet bağlantını kontrol et.","Session could not be verified. Your local QA records are retained; check your connection.");break;
            default:m=q("Giriş tamamlanamadı. Bağlantını ve hesabını kontrol et.","Sign-in could not complete. Check your connection and account.");
        }
        message(q("İşlem tamamlanamadı","Could not complete"),m);
    }
    private void complete(){busy=false;a.openStartGuest();}
    private CloudLogin.Done result(Runnable success){return new CloudLogin.Done(){public void ok(){busy=false;if(!a.isFinishing()&&!a.isDestroyed())success.run();}public void error(String code){busy=false;if(!a.isFinishing()&&!a.isDestroyed())err(code);}};}
    private void adultThen(Runnable run){
        if(a.store.admitted()){run.run();return;}
        new AlertDialog.Builder(a).setTitle(q("18+ ve veri koşulları","18+ and data terms")).setMessage(q("Yalnızca gerçek QA testleri. Firebase kimlik doğrulaması seçtiğin e-posta veya Google sağlayıcısıyla hesabı doğrular. QA kayıtların cihazda kalır; çevrimiçi ekip veya Google Play katılımı/onayı oluşturulmaz. Nova kurulum veya değerlendirme için verilmez.\n\n","Genuine QA only. Firebase verifies your account via your chosen email or Google provider. QA records stay on device; no online team or Google Play participation/approval is created. Nova is not for installs or ratings.\n\n")+a.hub.privacy()).setNegativeButton(q("Vazgeç","Cancel"),null).setPositiveButton(q("18 yaşındayım veya daha büyüğüm · Kabul et","I am 18 or older · Accept"),(x,y)->{a.store.admit();a.persist();run.run();}).show();
    }
    private void google(){
        if(!cloud.googleConfigured()){err("google_config");return;}
        adultThen(()->{busy=true;cloud.google(result(this::complete));});
    }
    void show(String mode){
        if(busy)return;boolean recovering="reset".equals(mode),register="signup".equals(mode);
        layout();logo();gap(7);
        text(recovering?q("Şifreni yenile","Reset your password"):q("Hesabını oluştur","Create your account"),31,0xff111940,true,true,9);
        text(recovering?q("E-postana şifre yenileme bağlantısı gönder.","Send a password reset link to your email."):q("Test ekibin seni bekliyor.","Your QA team is waiting."),17,0xff60577d,true,true,25);
        if(!cloud.configured())text(q("Hesap sağlayıcısı yapılandırılıyor","Account provider configuration pending"),12,PURPLE,true,true,10);
        if(!recovering){
            LinearLayout tabs=new LinearLayout(a);tabs.setPadding(u(3),u(3),u(3),u(3));tabs.setBackground(bg(0xffefe9fa,30,0));body.addView(tabs,lp(-1,45));
            for(int n=0;n<2;n++){boolean signup=n==0,selected=signup==register;TextView tab=label(signup?q("Kayıt ol","Register"):q("Giriş yap","Sign in"),16,selected?WHITE:0xff514961,true,true);tab.setGravity(Gravity.CENTER);tab.setBackground(selected?gradient(25):bg(0xffefe9fa,25,0));if(selected)tab.setElevation(u(3));tab.setSelected(selected);tabs.addView(tab,new LinearLayout.LayoutParams(0,-1,1));click(tab,()->show(signup?"signup":"signin"));}
            gap(23);LinearLayout g=new LinearLayout(a);g.setGravity(Gravity.CENTER);g.setBackground(bg(WHITE,24,0xff6b5c88));body.addView(g,lp(-1,48));ImageView mark=new ImageView(a);mark.setImageResource(R.drawable.google_mark);mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);g.addView(mark,lp(23,23));TextView googleText=label(q("Google ile devam et","Continue with Google"),16,0xff131839,true,true);googleText.setPadding(u(14),0,0,0);g.addView(googleText,lp(-2,-2));g.setContentDescription(q("Google ile devam et","Continue with Google"));click(g,this::google);
            if(!cloud.googleConfigured())text(q("Google yapılandırması gerekli","Google setup required"),11,GRAY,false,true,2);gap(10);
            LinearLayout sep=new LinearLayout(a);sep.setGravity(Gravity.CENTER_VERTICAL);View left=new View(a);left.setBackgroundColor(0xffcbc0e2);sep.addView(left,new LinearLayout.LayoutParams(0,d(1),1));TextView or=label(q("veya","or"),15,0xff635780,true,true);or.setPadding(u(12),0,u(12),0);sep.addView(or,lp(-2,26));View right=new View(a);right.setBackgroundColor(0xffcbc0e2);sep.addView(right,new LinearLayout.LayoutParams(0,d(1),1));body.addView(sep,lp(-1,28));gap(12);
        }
        EditText email=edit(q("E-posta","Email"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,254);
        EditText pass=recovering?null:password(q("Şifre","Password"));EditText confirm=register?password(q("Şifreyi doğrula","Confirm password")):null;
        if(!register&&!recovering){TextView forgot=label(q("Şifremi unuttum","Forgot password"),14,PURPLE,true,false);forgot.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);body.addView(forgot,lp(-1,24));click(forgot,()->show("reset"));gap(13);}
        String action=recovering?q("Şifremi yenile","Reset password"):register?q("Hesap oluştur","Create account"):q("Giriş yap","Sign in");
        TextView primary=control(action+"  →",18,WHITE,PURPLE,0,27,46,()->{
            if(!cloud.configured()){err("config");return;}
            String emailValue=email.getText().toString().trim(),password=pass==null?"":pass.getText().toString();
            if(confirm!=null&&!password.equals(confirm.getText().toString())){message(q("Şifreleri kontrol et","Check passwords"),q("İki şifre aynı olmalı.","Both passwords must match."));return;}
            if(!CloudLogin.validEmail(emailValue)||(!recovering&&!CloudLogin.validPassword(password))){err("validation");return;}
            // Consent before contacting any provider. Passwords are not stored by this app.
            adultThen(()->{
                if(pass!=null)pass.setText("");if(confirm!=null)confirm.setText("");busy=true;
                if(recovering)cloud.reset(emailValue,result(()->message(q("Şifre yenileme","Password reset"),q("Hesap kayıtlıysa şifre yenileme bağlantısı gönderilir. E-postanı kontrol et.","If the account is registered, a reset link is sent. Check your email."))));
                else if(register)cloud.register(emailValue,password,result(this::complete));
                else cloud.signIn(emailValue,password,result(this::complete));
            });
        });
        primary.setContentDescription(action);primary.setBackground(gradient(27));primary.setElevation(u(5));
        if(recovering){gap(15);control(q("Girişe dön","Back to sign in"),14,PURPLE,WHITE,0,10,42,()->show("signin"));}
        gap(register?49:69);languagePicker(mode);gap(38);
        control(q("Gizlilik ve koşullar","Privacy and terms"),12,GRAY,WHITE,0,8,40,()->message(q("Gizlilik ve koşullar","Privacy and terms"),q("Hesap yalnızca Firebase Authentication ile doğrulanır. Şifreyi uygulama kendi veritabanında saklamaz. QA kayıtların cihazda kalır; Google Play katılımı/onayı veya otomatik paylaşım oluşturulmaz.\n\n","Account authentication uses Firebase Authentication. The app does not store passwords in its own database. QA records stay on device; Google Play participation/approval or automatic sharing is not created.\n\n")+a.hub.privacy()));
    }
    void openFromProfile(){show("signin");}
    void verifyCached(){if(cloud.hasCachedUser())cloud.refresh(result(a::settings));else show("signin");}
    void sendVerification(){cloud.sendVerification(result(()->message(q("E-posta doğrulama","Email verification"),q("Doğrulama bağlantısı Firebase tarafından gönderildi.","Firebase sent the verification link."))));}
}
