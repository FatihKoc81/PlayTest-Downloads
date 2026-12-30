package com.fatihkoc.testersqajournal;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    private LinearLayout body;private boolean busy;private int airy;
    LoginScreen(MainActivity a,CloudLogin cloud){this.a=a;this.cloud=cloud;}
    private int d(int n){return a.dp(n);}private String q(String tr,String en){return a.q(tr,en);}
    private GradientDrawable bg(int col,int radius,int stroke){return stroke==0?a.bg(col,radius):a.outline(col,radius,stroke);}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:d(w),h<0?h:d(h));}
    private void gap(int h){body.addView(new View(a),lp(-1,h));}
    private TextView label(String text,int size,int ink,boolean bold,boolean center){TextView x=new TextView(a);x.setText(text);x.setTextSize(size);x.setTextColor(ink);x.setTypeface(Typeface.DEFAULT,bold?Typeface.BOLD:Typeface.NORMAL);x.setIncludeFontPadding(false);if(center)x.setGravity(Gravity.CENTER);return x;}
    private void text(String s,int size,int ink,boolean bold,boolean center,int bottom){TextView x=label(s,size,ink,bold,center);LinearLayout.LayoutParams z=lp(-1,-2);z.bottomMargin=d(bottom);body.addView(x,z);}
    private void click(View x,Runnable run){x.setFocusable(true);x.setClickable(true);x.setOnClickListener(v->{if(!busy)run.run();});}
    private TextView control(String title,int size,int ink,int fill,int edge,int radius,int height,Runnable go){TextView x=label(title,size,ink,true,true);x.setGravity(Gravity.CENTER);x.setMinHeight(d(height));x.setPadding(d(8),0,d(8),0);x.setBackground(bg(fill,radius,edge));body.addView(x,lp(-1,height));click(x,go);return x;}
    private void layout(){
        a.base("login");airy=Math.max(0,Math.min(3,(a.getResources().getConfiguration().screenHeightDp-660)/55));a.page.setBackgroundColor(WHITE);a.page.setPadding(d(20),d(34+airy*4),d(20),d(24));a.getWindow().setStatusBarColor(WHITE);a.getWindow().setNavigationBarColor(WHITE);
        body=a.vertical();body.setGravity(Gravity.CENTER_HORIZONTAL);int width=Math.min(440,Math.max(260,a.getResources().getDisplayMetrics().widthPixels*160/a.getResources().getDisplayMetrics().densityDpi-40));LinearLayout.LayoutParams bp=lp(width,-2);bp.gravity=Gravity.CENTER_HORIZONTAL;a.page.addView(body,bp);
    }
    private void languagePicker(String mode){
        int width=Math.min(440,Math.max(260,a.getResources().getDisplayMetrics().widthPixels*160/a.getResources().getDisplayMetrics().densityDpi-40));
        final int cell=Math.max(84,(width-4)/3),margin=(width-cell)/2,index=AppLanguage.index();
        final float[] down={0,0};final boolean[] dragging={false};
        HorizontalScrollView scroll=new HorizontalScrollView(a){
            @Override public boolean dispatchTouchEvent(MotionEvent e){
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){down[0]=e.getX();down[1]=e.getY();dragging[0]=false;}
                if(action==MotionEvent.ACTION_MOVE){float dx=e.getX()-down[0],dy=e.getY()-down[1];if(Math.abs(dx)>d(14)&&Math.abs(dx)>Math.abs(dy)){dragging[0]=true;getParent().requestDisallowInterceptTouchEvent(true);}}
                if(action==MotionEvent.ACTION_UP&&dragging[0]){
                    float dx=down[0]-e.getX();int step=Math.round(dx/d(cell));if(step==0&&Math.abs(dx)>d(18))step=dx>0?1:-1;
                    int n=Math.max(0,Math.min(AppLanguage.CODES.length-1,index+step));
                    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();getParent().requestDisallowInterceptTouchEvent(false);dragging[0]=false;
                    if(n!=index)post(()->{a.applyLanguage(AppLanguage.CODES[n]);show(mode);});else smoothScrollTo(index*d(cell),0);return true;
                }
                if(action==MotionEvent.ACTION_CANCEL){dragging[0]=false;getParent().requestDisallowInterceptTouchEvent(false);post(()->smoothScrollTo(index*d(cell),0));}
                return super.dispatchTouchEvent(e);
            }
        };scroll.setHorizontalScrollBarEnabled(false);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);scroll.setBackground(bg(LAV,16,0));scroll.setContentDescription(q("Dil seçmek için kaydırın","Swipe to choose language"));body.addView(scroll,lp(-1,48));
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(d(margin),d(4),d(margin),d(4));scroll.addView(row,new HorizontalScrollView.LayoutParams(-2,-1));
        for(int i=0;i<AppLanguage.CODES.length;i++){final int n=i;boolean selected=i==index;TextView chip=label(AppLanguage.NAMES[i],14,selected?PURPLE:GRAY,true,true);chip.setGravity(Gravity.CENTER);chip.setBackground(bg(selected?WHITE:LAV,14,selected?PURPLE:0));chip.setSelected(selected);chip.setMaxLines(1);chip.setPadding(d(3),0,d(3),0);row.addView(chip,lp(cell,-1));click(chip,()->{if(n!=index){a.applyLanguage(AppLanguage.CODES[n]);show(mode);}else scroll.smoothScrollTo(index*d(cell),0);});}
        scroll.post(()->scroll.scrollTo(index*d(cell),0));
    }
    private void logo(){ImageView icon=new ImageView(a);icon.setImageResource(R.drawable.owner_neon_icon);icon.setContentDescription("Test Pro+");icon.setBackground(bg(0xff1b1136,24,0));icon.setClipToOutline(true);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);LinearLayout.LayoutParams p=lp(86,86);p.gravity=Gravity.CENTER_HORIZONTAL;body.addView(icon,p);}
    private EditText edit(String hint,int type,int max){EditText e=new EditText(a);e.setSingleLine(true);e.setTextColor(INK);e.setHintTextColor(GRAY);e.setTextSize(16);e.setHint(hint);e.setContentDescription(hint);e.setInputType(type);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setPadding(d(14),0,d(13),0);e.setBackground(bg(WHITE,15,LINE));body.addView(e,lp(-1,52));gap(11+airy);return e;}
    private EditText password(String hint){
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setBackground(bg(WHITE,15,LINE));body.addView(row,lp(-1,52));
        EditText e=new EditText(a);e.setSingleLine(true);e.setTextColor(INK);e.setHintTextColor(GRAY);e.setTextSize(16);e.setHint(hint);e.setContentDescription(hint);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);e.setTransformationMethod(PasswordTransformationMethod.getInstance());e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});e.setPadding(d(14),0,0,0);e.setBackgroundColor(Color.TRANSPARENT);row.addView(e,new LinearLayout.LayoutParams(0,-1,1));
        TextView toggle=label("◉",19,GRAY,true,true);toggle.setGravity(Gravity.CENTER);toggle.setContentDescription(q("Şifreyi göster","Show password"));row.addView(toggle,lp(48,-1));click(toggle,()->{boolean hidden=e.getTransformationMethod() instanceof PasswordTransformationMethod;e.setTransformationMethod(hidden?HideReturnsTransformationMethod.getInstance():PasswordTransformationMethod.getInstance());e.setSelection(e.length());toggle.setContentDescription(hidden?q("Şifreyi gizle","Hide password"):q("Şifreyi göster","Show password"));});gap(11+airy);return e;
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
        layout();logo();gap(18+airy*2);
        text(recovering?q("Şifreni yenile","Reset your password"):register?q("Hesabını oluştur","Create your account"):q("Yeniden hoş geldin","Welcome back"),29,INK,true,true,8);
        text(recovering?q("E-postana şifre yenileme bağlantısı gönder.","Send a password reset link to your email."):register?q("Test ekibin seni bekliyor.","Your QA team is waiting."):q("Test ekibin seni bekliyor.","Your QA team is waiting."),15,GRAY,false,true,11);
        if(!cloud.configured())text(q("Hesap sağlayıcısı yapılandırılıyor","Account provider configuration pending"),12,PURPLE,true,true,10);else gap(8+airy*2);
        if(!recovering){
            LinearLayout tabs=new LinearLayout(a);tabs.setPadding(d(5),d(5),d(5),d(5));tabs.setBackground(bg(LAV,28,0));body.addView(tabs,lp(-1,50));
            for(int n=0;n<2;n++){boolean signup=n==0,selected=signup==register;TextView tab=label(signup?q("Kayıt ol","Register"):q("Giriş yap","Sign in"),15,selected?PURPLE:GRAY,true,true);tab.setGravity(Gravity.CENTER);tab.setBackground(bg(selected?WHITE:LAV,23,selected?PURPLE:0));tabs.addView(tab,new LinearLayout.LayoutParams(0,-1,1));click(tab,()->show(signup?"signup":"signin"));}
            gap(16+airy*2);LinearLayout g=new LinearLayout(a);g.setGravity(Gravity.CENTER);g.setBackground(bg(WHITE,27,0xff5c5d78));body.addView(g,lp(-1,48));ImageView mark=new ImageView(a);mark.setImageResource(R.drawable.google_mark);mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);g.addView(mark,lp(23,23));TextView googleText=label(q("Google ile devam et","Continue with Google"),16,INK,true,true);googleText.setPadding(d(14),0,0,0);g.addView(googleText,lp(-2,-2));g.setContentDescription(q("Google ile devam et","Continue with Google"));click(g,this::google);
            if(!cloud.googleConfigured())text(q("Google yapılandırması gerekli","Google setup required"),11,GRAY,false,true,2);gap(10);
            LinearLayout sep=new LinearLayout(a);sep.setGravity(Gravity.CENTER_VERTICAL);View left=new View(a);left.setBackgroundColor(LINE);sep.addView(left,new LinearLayout.LayoutParams(0,d(1),1));TextView or=label(q("veya","or"),13,GRAY,false,true);or.setPadding(d(13),0,d(13),0);sep.addView(or,lp(-2,26));View right=new View(a);right.setBackgroundColor(LINE);sep.addView(right,new LinearLayout.LayoutParams(0,d(1),1));body.addView(sep,lp(-1,28));gap(8+airy);
        }
        EditText email=edit(q("E-posta","Email"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,254);
        EditText pass=recovering?null:password(q("Şifre","Password"));EditText confirm=register?password(q("Şifreyi doğrula","Confirm password")):null;
        String action=recovering?q("Şifremi yenile","Reset password"):register?q("Hesap oluştur","Create account"):q("Giriş yap","Sign in");
        control(action,16,WHITE,PURPLE,0,25,50,()->{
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
        gap(15+airy);if(!register)control(recovering?q("Girişe dön","Back to sign in"):q("Şifremi unuttum","Forgot password"),14,PURPLE,WHITE,0,10,42,()->show(recovering?"signin":"reset"));
        gap(14+airy*2);languagePicker(mode);gap(9);control(q("Yerel kayıtlarımla devam et","Continue with local records"),12,GRAY,WHITE,0,8,36,()->{if(!a.store.admitted())a.admission();else a.openStartGuest();});
        gap(10);control(q("Gizlilik ve koşullar","Privacy and terms"),12,GRAY,WHITE,0,8,40,()->message(q("Gizlilik ve koşullar","Privacy and terms"),q("Hesap yalnızca Firebase Authentication ile doğrulanır. Şifreyi uygulama kendi veritabanında saklamaz. QA kayıtların cihazda kalır; Google Play katılımı/onayı veya otomatik paylaşım oluşturulmaz.\n\n","Account authentication uses Firebase Authentication. The app does not store passwords in its own database. QA records stay on device; Google Play participation/approval or automatic sharing is not created.\n\n")+a.hub.privacy()));
    }
    void openFromProfile(){show("signin");}
    void verifyCached(){if(cloud.hasCachedUser())cloud.refresh(result(a::settings));else show("signin");}
    void sendVerification(){cloud.sendVerification(result(()->message(q("E-posta doğrulama","Email verification"),q("Doğrulama bağlantısı Firebase tarafından gönderildi.","Firebase sent the verification link."))));}
}
