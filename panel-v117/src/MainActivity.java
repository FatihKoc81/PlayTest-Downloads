package com.fatihkoc.playpanel;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.*;
import com.fatihkoc.playpanel.owner.*;
import java.util.Map;
import java.util.Collections;

/** Owner-only dashboard. Imported observations and a verified fresh server response are never conflated. */
public final class MainActivity extends Activity {
 static final int BG=0xff07111e, PANEL=0xff102033, CARD=0xff101e30, FG=0xfff3f7ff,
   SUB=0xffa6b8cf, MUTED=0xff8197b0, ACC=0xff50e5c4, BLUE=0xff81b6ff, WARN=0xfff1bb77,
   LINE=0xff263b53, STRONG=0xff17354b, DIM=0xff0c1828;
 static final int AUTH=101, IMPORT=102;
 static final long LIVE_TTL_MS=120000, POLL_MS=60000;
 private static final Locale TR=new Locale("tr","TR");
 private boolean unlocked=false, authPending=false, importPending=false, foreground=false, refreshing=false, serverOk=false;
 private long paused=0, verifiedElapsed=0, lastAttemptElapsed=0;
 private int requestEpoch=0;
 private String serverStatus="", verifiedAt="", filter="Tümü";
 private Snapshot snap;
 private Vault vault;
 private LivePanel live;
 private OwnerFirebaseAdapter ownerFirebase;
 private ProductionOwnerAdapter prodFirebase;
 private boolean showPlay=true,prodSigned=false,prodBusy=false,prodVerified=false;
 private long prodVerifiedElapsed=0,prodAttemptElapsed=-60000;
 private String prodStatus="Play ölçümleri için sahip girişi gerekli";
 private Map<String,ProductionOwnerAdapter.Counts> prodCounts=Collections.emptyMap();
 private boolean ownerSigned=false,ownerBusy=false,ownerVerified=false;
 private long ownerVerifiedElapsed=0,ownerAttemptElapsed=-60000; private boolean advanced=false;
 private String ownerStatus="Firebase sahibi ile Google girişi gerekli";
 private Map<String,OwnerFirebaseAdapter.Counts> qaCounts=Collections.emptyMap();
 private android.net.Uri pendingExternalFile;
 private LinearLayout page,root;
 private long prodVerifiedWall=0;
 private ScrollView scroll;
 // -1: summary, -2: settings, -3: applications, >=0: detail
 private int detail=-1;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable poll=new Runnable(){public void run(){
  if(foreground&&unlocked&&!authPending&&!importPending){if(detail!=-2&&live.configured()&&!refreshing)refresh(false);if(ownerSigned&&!ownerBusy)ownerRefresh(false);if(prodSigned&&!prodBusy)prodRefresh(false);else render(true);}
  schedulePoll();
 }};
 private boolean qaDemo=false;
 @Override public void onCreate(Bundle b){super.onCreate(b);vault=new Vault(this);live=new LivePanel(this);pendingExternalFile=externalFile(getIntent());if(startQaDemo())return;dashboard();unlock(false);}
 // Yalnız qademo derlemesinde QaDemo sınıfı bulunur; yayın paketinde bu yol hiç çalışmaz.
 @SuppressWarnings("unchecked") private boolean startQaDemo(){if(!getIntent().getBooleanExtra("qa_demo",false))return false;try{Object m=Class.forName("com.fatihkoc.playpanel.owner.QaDemo").getMethod("counts").invoke(null);qaDemo=true;unlocked=true;prodSigned=true;prodVerified=true;prodVerifiedElapsed=SystemClock.elapsedRealtime();prodVerifiedWall=System.currentTimeMillis();prodCounts=(Map<String,ProductionOwnerAdapter.Counts>)m;prodStatus="Sanal telefon denemesi";dashboard();return true;}catch(Exception e){return false;}}
 @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);android.net.Uri u=externalFile(i);if(u!=null){pendingExternalFile=u;if(unlocked)reviewExternal();else unlock(true);}}
 private android.net.Uri externalFile(Intent i){if(i==null||!"application/json".equals(i.getType()))return null;android.net.Uri u=null;if(Intent.ACTION_VIEW.equals(i.getAction()))u=i.getData();else if(Intent.ACTION_SEND.equals(i.getAction())){Object x=i.getParcelableExtra(Intent.EXTRA_STREAM);if(x instanceof android.net.Uri)u=(android.net.Uri)x;}return u!=null&&"content".equals(u.getScheme())?u:null;}
 private void reviewExternal(){android.net.Uri u=pendingExternalFile;pendingExternalFile=null;if(u!=null&&unlocked)readFile(u);}
 private void readFile(android.net.Uri u){try(InputStream in=getContentResolver().openInputStream(u)){if(in==null)throw new IOException();ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] a=new byte[2048];int n;while((n=in.read(a))!=-1){if(b.size()+n>65536)throw new IOException();b.write(a,0,n);}review(new String(b.toByteArray(),StandardCharsets.UTF_8));}catch(Exception e){msg("Dosya okunamadı","En fazla 64 KB JSON ölçüm dosyası seçin.");}}
 @Override protected void onPause(){super.onPause();foreground=false;paused=SystemClock.elapsedRealtime();handler.removeCallbacks(poll);}
 @Override protected void onResume(){super.onResume();foreground=true;if(unlocked&&!importPending&&!authPending&&paused>0&&SystemClock.elapsedRealtime()-paused>120000){lock();unlock(false);}else if(unlocked&&!authPending&&!importPending&&live.configured()&&!refreshing&&(!verifiedLink()||SystemClock.elapsedRealtime()-verifiedElapsed>POLL_MS)){refresh(false);}else if(unlocked){render(true);}if(unlocked&&ownerSigned&&!ownerBusy&&!qaLink()&&SystemClock.elapsedRealtime()-ownerAttemptElapsed>=55000)ownerRefresh(false);schedulePoll();}
 @Override protected void onDestroy(){handler.removeCallbacks(poll);requestEpoch++;
  if(ownerFirebase!=null){try{ownerFirebase.closeForRecreation();}catch(Exception ignored){}ownerFirebase=null;}
  if(prodFirebase!=null){try{prodFirebase.closeForRecreation();}catch(Exception ignored){}prodFirebase=null;}
  qaCounts=Collections.emptyMap();prodCounts=Collections.emptyMap();ownerVerified=false;prodVerified=false;unlocked=false;super.onDestroy();}
 private void schedulePoll(){handler.removeCallbacks(poll);if(foreground&&unlocked&&(live.configured()||ownerSigned||prodSigned))handler.postDelayed(poll,POLL_MS);}
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private void msg(String title,String message){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("Tamam",null).show();}
 private void resetLive(){serverOk=false;verifiedElapsed=0;lastAttemptElapsed=0;serverStatus="";verifiedAt="";refreshing=false;requestEpoch++;}
 // Kilit yalnız ekrandaki veriyi kapatır; Google oturumu telefonda kalır. Çıkış yalnız "çıkış" düğmesiyle.
 private void lock(){parkOwner();parkProd();resetLive();unlocked=false;snap=null;pendingExternalFile=null;handler.removeCallbacks(poll);dashboard();}
 private void unlock(boolean explain){if(authPending)return;KeyguardManager km=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);if(km==null||!km.isDeviceSecure()){if(explain)msg("Cihaz kilidi gerekli","Sahip verisini açmak ve içe aktarmak için Android ekran kilidi (PIN, desen veya parola) etkin olmalıdır.");return;}Intent i=km.createConfirmDeviceCredentialIntent("FK Play Panel","Yalnızca cihaz sahibi özel ölçümleri açabilir.");if(i==null){if(explain)msg("Kimlik doğrulanamadı","Android ekran kilidi doğrulaması kullanılamıyor.");return;}authPending=true;startActivityForResult(i,AUTH);}
 private void load(){try{snap=vault.load();}catch(Exception e){snap=null;msg("Kayıt okunamadı","Özel kayıt doğrulanamadı. Yeni geçerli dosya içe aktarabilir veya yerel kaydı silebilirsiniz.");}}
 private boolean verifiedLink(){return unlocked&&serverOk&&verifiedElapsed>0&&SystemClock.elapsedRealtime()-verifiedElapsed<=LIVE_TTL_MS;}
 private boolean fresh(JSONObject m){if(!verifiedLink()||m==null||snap==null||snap.fixture)return false;try{OffsetDateTime measured=OffsetDateTime.parse(m.getString("asOf"));long age=Duration.between(measured,OffsetDateTime.now()).getSeconds();return age>=-10&&age<=120;}catch(Exception e){return false;}}
 private JSONObject liveMetric(String p,String k){JSONObject m=metric(p,k);if(!fresh(m))return null;if("todayUnique".equals(k)&&!LocalDate.now(ZoneId.of("Europe/Istanbul")).toString().equals(m.optString("date")))return null;return m;}
 private void refresh(boolean manual){if(!unlocked){if(manual)unlock(true);return;}if(refreshing)return;
  if(!live.configured()){if(manual){settings();}return;}
  refreshing=true;lastAttemptElapsed=SystemClock.elapsedRealtime();final int generation=++requestEpoch;final Snapshot old=snap;
  render(true);
  new Thread(()->{
   final LivePanel.Result result=live.fetch(old);
   runOnUiThread(()->{
    if(generation!=requestEpoch||isFinishing()||isDestroyed()||!unlocked)return;
    refreshing=false;
    if(result!=null&&result.ok&&result.snapshot!=null){try{vault.save(result.snapshot);snap=result.snapshot;serverOk=true;verifiedElapsed=SystemClock.elapsedRealtime();verifiedAt=OffsetDateTime.now().toString();serverStatus=result.status==null?"Yetkili sunucu yanıtı alındı.":result.status;}catch(Exception e){serverOk=false;verifiedElapsed=0;serverStatus="Sunucu yanıtı güvenli kayda yazılamadı.";}}
    else{serverOk=false;verifiedElapsed=0;serverStatus=result==null||result.status==null?"Sunucuya ulaşılamadı.":result.status;}
    if(foreground)render(true);schedulePoll();
   });
  },"fk-panel-sync").start();
 }
 private GradientDrawable shape(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 private GradientDrawable gradient(int start,int end,int radius,int stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 private LinearLayout col(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);return c;}
 private TextView label(String v,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(v);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);t.setLineSpacing(dp(2),1);t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));return t;}
 private TextView text(LinearLayout c,String v,int size,int color,boolean bold){TextView t=label(v,size,color,bold);LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.bottomMargin=dp(5);c.addView(t,l);return t;}
 private void space(LinearLayout c,int h){View v=new View(this);c.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
 private LinearLayout row(LinearLayout p){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);p.addView(r,new LinearLayout.LayoutParams(-1,-2));return r;}
 private void divider(LinearLayout c){View v=new View(this);v.setBackgroundColor(LINE);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(1));p.setMargins(0,dp(8),0,dp(8));c.addView(v,p);}
 private LinearLayout card(LinearLayout p,int color){LinearLayout c=col();c.setPadding(dp(14),dp(13),dp(14),dp(13));c.setBackground(shape(color,18,LINE));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.bottomMargin=dp(11);p.addView(c,l);return c;}
 private Button btn(LinearLayout p,String title,boolean primary,Runnable action,boolean equal){Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextColor(primary?BG:FG);b.setTextSize(13);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setMinimumHeight(dp(48));b.setMinHeight(dp(48));b.setPadding(dp(8),dp(4),dp(8),dp(4));b.setBackground(shape(primary?ACC:STRONG,12,primary?0:LINE));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(equal?0:-1,-2,equal?1:0);l.setMargins(dp(3),dp(4),dp(3),dp(3));p.addView(b,l);b.setOnClickListener(v->action.run());return b;}
 // Google-approved multicolor G asset, white pill, high-contrast official Google Sans Medium.
 private void styleGoogleButton(Button b,String text,String description){
  b.setAllCaps(false);b.setText(text);b.setContentDescription(description);b.setTextColor(0xff1f1f1f);b.setTextSize(14);
  try{b.setTypeface(getResources().getFont(com.fatihkoc.playpanel.testbuild.R.font.google_sans));}catch(Exception ignored){b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));}
  b.setLetterSpacing(0);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(12),dp(6),dp(12),dp(6));b.setGravity(Gravity.CENTER);b.setSingleLine(true);
  android.graphics.drawable.Drawable g=getDrawable(com.fatihkoc.playpanel.testbuild.R.drawable.google_g_official);
  if(g!=null){g=g.mutate();int h=dp(20);int w=Math.round(h*(g.getIntrinsicWidth()/(float)Math.max(1,g.getIntrinsicHeight())));g.setBounds(0,0,w,h);b.setCompoundDrawablesRelative(g,null,null,null);b.setCompoundDrawablePadding(dp(10));}
  GradientDrawable surface=shape(0xffffffff,24,0xff747775);
  b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x18000000),surface,null));b.setStateListAnimator(null);
 }
 private Button googleButton(LinearLayout parent,String description,Runnable action){
  Button b=new Button(this);styleGoogleButton(b,"Google ile giriş yap",description);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(3),dp(5),dp(3),dp(5));parent.addView(b,lp);b.setOnClickListener(v->action.run());return b;
 }
 private void base(){
  // The owner may capture unlocked overview, list and detail views. Keep authentication,
  // configured server settings, and credential dialog capture protected.
  if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);
  if(!unlocked||(detail==-2&&advanced&&live.configured()))getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
  getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);
  root=col();root.setBackgroundColor(BG);root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);}else v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
  page=col();page.setPadding(dp(16),dp(14),dp(16),dp(16));scroll.addView(page);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);nav.setGravity(Gravity.CENTER_VERTICAL);nav.setBackground(shape(DIM,0,LINE));nav.setPadding(dp(10),dp(6),dp(10),dp(6));
  navItem(nav,"▥","Özet",detail==-1,this::dashboard);
  navItem(nav,"▦","Uygulamalar",detail==-3||detail>=0,this::applications);
  navItem(nav,"⚙","Ayarlar",detail==-2,this::settings);
  root.addView(nav,new LinearLayout.LayoutParams(-1,-2));setContentView(root);root.requestApplyInsets();
 }
 private void navItem(LinearLayout nav,String icon,String title,boolean selected,Runnable go){LinearLayout item=col();item.setGravity(Gravity.CENTER);item.setPadding(dp(3),dp(6),dp(3),dp(5));if(selected)item.setBackground(shape(STRONG,14,LINE));
  TextView glyph=label(icon,22,selected?ACC:MUTED,true);glyph.setGravity(Gravity.CENTER);item.addView(glyph,new LinearLayout.LayoutParams(-1,-2));TextView caption=label(title,12,selected?ACC:SUB,true);caption.setGravity(Gravity.CENTER);item.addView(caption,new LinearLayout.LayoutParams(-1,-2));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),0,dp(3),0);nav.addView(item,p);item.setContentDescription(title);item.setOnClickListener(v->go.run());item.setFocusable(true);}
 private void header(String heading,String sub){LinearLayout top=row(page);ImageView logo=new ImageView(this);logo.setImageResource(com.fatihkoc.playpanel.testbuild.R.drawable.ic_panel);top.addView(logo,new LinearLayout.LayoutParams(dp(44),dp(44)));LinearLayout title=col();title.setPadding(dp(11),0,0,0);text(title,heading,21,FG,true);text(title,sub,12,SUB,false);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));space(page,10);}
 private String clock(long ms){ZonedDateTime t=Instant.ofEpochMilli(ms).atZone(ZoneId.of("Europe/Istanbul"));boolean today=t.toLocalDate().equals(LocalDate.now(ZoneId.of("Europe/Istanbul")));return t.format(DateTimeFormatter.ofPattern(today?"HH:mm":"dd.MM HH:mm",TR));}
 private long[] latestProd(){if(!prodLink())return null;long best=0;int at=-1;for(int i=0;i<OwnerCountCore.SLUGS.length;i++){ProductionOwnerAdapter.Counts c=prodCounts.get(OwnerCountCore.SLUGS[i]);if(c!=null&&c.last!=null&&c.last>best){best=c.last;at=i;}}return at<0?null:new long[]{best,at};}
 // Yenile çubuğu kaydırılan alanın dışında, alt menünün hemen üstünde durur; hiçbir ekranda kesilmez.
 private void stickyBar(String note,String title,boolean enabled,Runnable action){if(root==null)return;LinearLayout bar=new LinearLayout(this);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(14),dp(8),dp(12),dp(8));bar.setBackground(shape(PANEL,0,LINE));
  TextView n=label(note,12,SUB,false);n.setMaxLines(2);bar.addView(n,new LinearLayout.LayoutParams(0,-2,1));
  Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextColor(enabled?BG:SUB);b.setTextSize(14);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setMinHeight(dp(46));b.setMinimumHeight(dp(46));b.setMinWidth(dp(124));b.setPadding(dp(16),dp(4),dp(16),dp(4));b.setBackground(shape(enabled?ACC:STRONG,14,enabled?0:LINE));b.setEnabled(enabled);b.setContentDescription(title);b.setOnClickListener(v->action.run());LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-2,-2);l.setMargins(dp(10),0,0,0);bar.addView(b,l);
  root.addView(bar,Math.max(0,root.getChildCount()-1),new LinearLayout.LayoutParams(-1,-2));}
 private String val(JSONObject m){return m==null?"—":number(m.optLong("value"));}
 private String number(long v){return String.format(TR,"%,d",v);}
 private JSONObject metric(String p,String k){return unlocked&&snap!=null?snap.metric(p,k):null;}
 private String formatted(String s){try{return OffsetDateTime.parse(s).atZoneSameInstant(ZoneId.of("Europe/Istanbul")).format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm",TR))+" TSİ";}catch(Exception e){return "Bilinmiyor";}}
 private String date(JSONObject m){if(m==null)return "";try{return LocalDate.parse(m.optString("date")).format(DateTimeFormatter.ofPattern("dd.MM",TR));}catch(Exception e){return "";}}
 private void state(LinearLayout c){String s;int color;if(!unlocked){s="KİLİTLİ · ÖZEL SAHİP VERİSİ";color=WARN;}else if(snap!=null&&snap.fixture){s="TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL";color=WARN;}else if(qaDemo){s="SANAL TELEFON DENEMESİ · ÖRNEK SAYILAR";color=WARN;}else if(showPlay&&prodLink()){s="PLAY ÖLÇÜM SUNUCUSU BAĞLI";color=ACC;}else if(!showPlay&&qaLink()){s="FIREBASE BAĞLI · QA ÖLÇÜMLERİ";color=ACC;}else if(prodBusy){s="PLAY SAHİP / CİHAZ DENETİMİ";color=BLUE;}else if(ownerBusy){s="FIREBASE YETKİSİ DENETLENİYOR";color=BLUE;}else if(verifiedLink()){s="HARİCİ RAPOR BAĞLI · YETKİLİ YANIT";color=ACC;}else{s="FIREBASE BAĞLI DEĞİL · PLAY KAYDI AYRI";color=BLUE;}text(c,s,10,color,true);}
 private boolean qaLink(){return unlocked&&ownerVerified&&ownerVerifiedElapsed>0&&SystemClock.elapsedRealtime()-ownerVerifiedElapsed<=LIVE_TTL_MS;}
 private OwnerFirebaseAdapter.Counts qaMetric(int index){if(!qaLink())return null;OwnerFirebaseAdapter.Counts c=qaCounts.get(OwnerCountCore.SLUGS[index]);return c==null||Math.abs(System.currentTimeMillis()-c.sourceTime)>LIVE_TTL_MS?null:c;}
 private boolean prodLink(){if(qaDemo)return unlocked;return unlocked&&prodVerified&&prodVerifiedElapsed>0&&SystemClock.elapsedRealtime()-prodVerifiedElapsed<=LIVE_TTL_MS;}
 private ProductionOwnerAdapter.Counts prodMetric(int index){if(!prodLink())return null;ProductionOwnerAdapter.Counts c=prodCounts.get(OwnerCountCore.SLUGS[index]);if(qaDemo)return c;return c==null||Math.abs(System.currentTimeMillis()-c.sourceTime)>LIVE_TTL_MS?null:c;}
 private String qaVal(Long v){return v==null?"—":number(v);}
 private String statusTitle(){if(!unlocked)return "Güvenli veri alanı";if(!live.configured())return "Canlı bağlantı yok";if(refreshing)return "Sunucu kontrol ediliyor";if(verifiedLink())return "Sunucu bağlantısı doğrulandı";return lastAttemptElapsed==0?"Sunucu yanıtı bekleniyor":"Sunucu çevrimdışı";}
 private String statusText(){if(!unlocked)return "Ölçümleri görüntülemek için cihaz kilidini açın.";if(!live.configured())return "Yetkili HTTPS kaynağınızı bağlayın. Play istatistikleri anlık çevrimiçi sayısı değildir.";if(refreshing)return "Yeni yanıt bekleniyor; görünen kayıtlar korunur.";if(verifiedLink())return serverStatus+". Anlık sayılar son 2 dakikalık gerçek eşzamanlı ölçüm varsa görünür.";return serverStatus.isEmpty()?"Henüz yetkili sunucu yanıtı alınmadı.":serverStatus;}
 private void compactStatus(){state(page);
  if(unlocked&&showPlay&&prodLink()){long[] l=latestProd();text(page,l==null?"Son açılış kaydı: son 7 günde yok":"Son açılış kaydı: "+clock(l[0])+" TSİ · "+Snapshot.NAMES[(int)l[1]],13,FG,true);}
  else if(unlocked&&showPlay&&prodSigned)text(page,prodBusy?"Sunucu okunuyor…":prodStatus,11,WARN,false);
  if(snap!=null)text(page,"Play Console dosyası: "+formatted(snap.captured.toString()),11,MUTED,false);else if(!unlocked||!showPlay)text(page,"Son veri: —",11,MUTED,false);
  if(unlocked&&!verifiedAt.isEmpty())text(page,"Son başarılı sunucu yanıtı: "+formatted(verifiedAt),11,ACC,false);
  if(!unlocked){btn(page,"Kilidi aç",true,()->unlock(true),false);}else if(live.configured()&&refreshing){text(page,"Ölçümler yenileniyor…",11,BLUE,false);}
  space(page,9);
 }
 private void section(String title,String meta){LinearLayout r=row(page);TextView a=label(title,17,FG,true);r.addView(a,new LinearLayout.LayoutParams(0,-2,1));TextView b=label(meta,11,MUTED,true);b.setGravity(Gravity.END);r.addView(b,new LinearLayout.LayoutParams(-2,-2));space(page,8);}
 private void dashboard(){detail=-1;buildDashboard();}
 private void buildDashboard(){base();header("FK PLAY PANEL","Özel sahip kontrol merkezi");compactStatus();section("Uygulamalarım",(snap==null?0:snap.knownApps())+"/8 Play kaydı");LinearLayout modes=row(page);
   btn(modes,"Play ölçümü",showPlay,()->{showPlay=true;dashboard();},true);btn(modes,"QA test ölçümü",!showPlay,()->{showPlay=false;dashboard();},true);
  LinearLayout table=col();table.setBackground(shape(CARD,14,LINE));table.setClipToOutline(true);page.addView(table,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout head=tableRow(table,0xff183249,35);tableHeading(head,"Uygulama",1.80f,Gravity.START);tableHeading(head,showPlay?"Şimdi":"QA anlık",1f,Gravity.CENTER);tableHeading(head,showPlay?"Bugün":"QA bugün",1f,Gravity.CENTER);tableHeading(head,showPlay?"7 gün":"QA toplam",1.05f,Gravity.CENTER);
  for(int i=0;i<Snapshot.PACKAGES.length;i++)overviewRow(table,i);
  space(page,9);LinearLayout help=card(page,PANEL);
  if(showPlay&&opensKnown()){text(help,"Büyük sayı: açılış. Her açılış ayrı sayılır; aynı telefondan 5 kez açılırsa 5 görünür. Küçük satır: kaç farklı telefon.",12,SUB,false);text(help,"Açılışlar 1.2.0 ile çıkan uygulama sürümlerinden gelir. Eski sürümler yalnız telefon sayısını ve son açılış saatini gönderir.",11,MUTED,false);}
  else if(showPlay){text(help,"Şu an sayılar farklı telefonu gösterir. Açılış sayısı için sunucu kuralı ve yeni uygulama sürümleri gerekiyor; gelince büyük sayı açılış olur.",12,SUB,false);}
  if(showPlay){text(help,"Şimdi: son 2 dakikada açılan · Bugün: TSİ gece yarısından beri · 7 gün: son 7 gün · —: kayıt yok",11,MUTED,false);}
  else text(help,"QA anlık: son 2 dk · bugün: TSİ · toplam: kayıtlı izinli kurulum.",11,SUB,false);
  text(help,"Testçi: Play Console dosyasından; + işareti en az demektir.",11,MUTED,false);
  if(showPlay){if(unlocked&&!prodSigned&&!prodBusy)googleButton(page,"Play sahibi Google ile bağlan",this::prodLogin);}
  else{if(unlocked&&!ownerSigned&&!ownerBusy)googleButton(page,"QA Google sahibiyle bağlan",this::ownerLogin);}
  if(!unlocked)stickyBar("Ölçümler kilitli","Kilidi aç",true,()->unlock(true));
  else if(showPlay&&prodSigned)stickyBar(prodBusy?"Sunucu okunuyor…":prodLink()&&prodVerifiedWall>0?"Son yenileme "+clock(prodVerifiedWall)+" · dakikada bir kendiliğinden":"Yenilenmedi · dokunup yeniden deneyin",prodBusy?"Yenileniyor…":"Yenile",!prodBusy,()->prodRefresh(true));
  else if(!showPlay&&ownerSigned)stickyBar(ownerBusy?"Sunucu okunuyor…":qaLink()?"QA ölçümleri güncel · dakikada bir kendiliğinden":"Yenilenmedi · dokunup yeniden deneyin",ownerBusy?"Yenileniyor…":"Yenile",!ownerBusy,()->ownerRefresh(true));
 }
 private LinearLayout tableRow(LinearLayout table,int color,int height){LinearLayout r=row(table);r.setBackgroundColor(color);r.setPadding(dp(10),dp(5),dp(8),dp(5));r.setMinimumHeight(dp(height));return r;}
 private void tableHeading(LinearLayout r,String title,float weight,int gravity){TextView t=label(title,11,ACC,true);t.setGravity(gravity|Gravity.CENTER_VERTICAL);t.setSingleLine(true);r.addView(t,new LinearLayout.LayoutParams(0,-2,weight));}
 private void overviewRow(LinearLayout table,int i){String p=Snapshot.PACKAGES[i];LinearLayout r=tableRow(table,i%2==0?CARD:0xff132438,48);LinearLayout nameCell=col();nameCell.setGravity(Gravity.CENTER_VERTICAL);TextView name=label(Snapshot.NAMES[i],13,FG,true);name.setMaxLines(2);name.setGravity(Gravity.START);nameCell.addView(name,new LinearLayout.LayoutParams(-1,-2));if(showPlay&&prodLink()){ProductionOwnerAdapter.Counts lz=prodMetric(i);TextView seen=label(lz!=null&&lz.last!=null?"Son açılış "+clock(lz.last):"Kayıt yok",11,lz!=null&&lz.last!=null?BLUE:MUTED,true);seen.setSingleLine(true);seen.setAutoSizeTextTypeUniformWithConfiguration(8,11,1,android.util.TypedValue.COMPLEX_UNIT_SP);nameCell.addView(seen,new LinearLayout.LayoutParams(-1,-2));}JSONObject enrolled=metric(p,"closedEnrolled"),cohort=metric(p,"cohortCount");TextView tester=label("Testçi "+testerValue(enrolled,cohort),10,enrolled!=null||cohort!=null?ACC:MUTED,true);tester.setSingleLine(true);tester.setAutoSizeTextTypeUniformWithConfiguration(8,10,1,android.util.TypedValue.COMPLEX_UNIT_SP);nameCell.addView(tester,new LinearLayout.LayoutParams(-1,-2));r.addView(nameCell,new LinearLayout.LayoutParams(0,-2,1.80f));
  OwnerFirebaseAdapter.Counts q=qaMetric(i);ProductionOwnerAdapter.Counts z=prodMetric(i);
  if(showPlay){
   // Büyük sayı: açılış (her açılış ayrı). Küçük satır: farklı telefon.
   tableValue(r,openVal(z==null?null:z.opensNow,z==null?null:z.current),phones(z==null?null:z.current),ACC,1f);
   tableValue(r,openVal(z==null?null:z.opensToday,z==null?null:z.today),phones(z==null?null:z.today),BLUE,1f);
   tableValue(r,openVal(z==null?null:z.opens7,z==null?null:z.total),phones(z==null?null:z.total),FG,1.05f);
  }else{
  tableValue(r,qaVal(q==null?null:q.current),"",ACC,1f);
  tableValue(r,qaVal(q==null?null:q.today),"",BLUE,1f);
  tableValue(r,qaVal(q==null?null:q.total),"",FG,1.05f);}
  r.setContentDescription(Snapshot.NAMES[i]+" ayrıntı");r.setOnClickListener(v->details(i));r.setFocusable(true);
  if(i<Snapshot.PACKAGES.length-1){View line=new View(this);line.setBackgroundColor(LINE);table.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));}
 }
 private boolean opensKnown(){if(!prodLink())return false;for(ProductionOwnerAdapter.Counts c:prodCounts.values())if(c!=null&&c.opens7!=null)return true;return false;}
 private String openVal(Long opens,Long phones){if(opens!=null&&opens>0)return number(opens);if(opens!=null&&phones!=null&&phones>0)return "0";if(opens!=null)return "—";return qaVal(phones);}
 private String phones(Long p){return p==null||!opensKnown()?"":number(p)+" tel.";}
 private String testerValue(JSONObject enrolled,JSONObject cohort){if(enrolled!=null)return val(enrolled);if(cohort!=null)return val(cohort)+"+";return "—";}
 private void tableValue(LinearLayout parent,String value,String sub,int color,float weight){LinearLayout cell=col();cell.setGravity(Gravity.CENTER);cell.setPadding(dp(2),0,dp(2),0);parent.addView(cell,new LinearLayout.LayoutParams(0,-2,weight));TextView number=label(value,16,value.equals("—")?MUTED:color,true);number.setGravity(Gravity.CENTER);number.setSingleLine(true);number.setAutoSizeTextTypeUniformWithConfiguration(10,16,1,android.util.TypedValue.COMPLEX_UNIT_SP);cell.addView(number,new LinearLayout.LayoutParams(-1,-2));if(!sub.isEmpty()){TextView day=label(sub,9,SUB,false);day.setGravity(Gravity.CENTER);day.setSingleLine(true);cell.addView(day,new LinearLayout.LayoutParams(-1,-2));}}
 private void applications(){detail=-3;buildApplications();}
 private void buildApplications(){base();header("Uygulamalar","Tüm portföy · ayrıntılı ölçümler");compactStatus();LinearLayout filters=row(page);for(String f:new String[]{"Tümü","Oyunlar","Uygulamalar"}){btn(filters,f,filter.equals(f),()->{filter=f;applications();},true);}space(page,8);section("Uygulama listesi",filter.equals("Tümü")?"8 kayıt":filter.equals("Oyunlar")?"5 kayıt":"3 kayıt");for(int i=0;i<Snapshot.PACKAGES.length;i++)if(filter.equals("Tümü")||filter.equals("Oyunlar")&&i<5||filter.equals("Uygulamalar")&&i>=5)app(i);}
 private void app(int i){String p=Snapshot.PACKAGES[i];LinearLayout c=card(page,CARD),r=row(c);int[] palette={0xff1d4c5b,0xff2a4b36,0xff233d65,0xff533b43,0xff4e4231,0xff243d60,0xff32455c,0xff264f4a};TextView badge=label(Snapshot.MARKS[i],16,FG,true);badge.setGravity(Gravity.CENTER);badge.setBackground(shape(palette[i],12,LINE));r.addView(badge,new LinearLayout.LayoutParams(dp(42),dp(42)));
  LinearLayout name=col();name.setPadding(dp(11),0,0,0);text(name,Snapshot.NAMES[i],16,FG,true);JSONObject count=metric(p,"closedEnrolled"),days=metric(p,"cohortDays"),cohort=metric(p,"cohortCount");String status=count!=null?"Testçi: "+val(count)+" kayıtlı":cohort!=null?"Testçi: "+val(cohort)+"+ (en az)":"Testçi: veri yok";if(days!=null)status+=" · "+val(days)+"/14 gün";text(name,status,11,SUB,false);r.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView chevron=label("›",25,MUTED,true);chevron.setGravity(Gravity.CENTER);r.addView(chevron,new LinearLayout.LayoutParams(dp(20),-2));
  divider(c);LinearLayout values=row(c);tiny(values,"Anlık",val(liveMetric(p,"connected")),ACC);tiny(values,"Bugün (TSİ)",val(liveMetric(p,"todayUnique")),BLUE);tiny(values,"İlk edinim",val(metric(p,"firstTimeUsers")),FG);c.setContentDescription(Snapshot.NAMES[i]+" ayrıntı");c.setOnClickListener(v->details(i));c.setFocusable(true);
 }
 private void tiny(LinearLayout r,String label,String value,int color){LinearLayout c=col();c.setPadding(dp(6),dp(1),dp(3),0);TextView number=text(c,value,21,color,true);number.setSingleLine(true);number.setAutoSizeTextTypeUniformWithConfiguration(14,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);text(c,label,11,SUB,false);r.addView(c,new LinearLayout.LayoutParams(0,-2,1));}
 private void details(int i){detail=i;buildDetails(i);}
 private void buildDetails(int i){base();btn(page,"‹ Uygulamalar",false,this::applications,false);String p=Snapshot.PACKAGES[i];space(page,7);text(page,Snapshot.NAMES[i],29,FG,true);text(page,p,11,MUTED,false);state(page);LinearLayout actions=row(page);btn(actions,"Play Console’da aç",false,()->openConsole(p),true);if(unlocked&&live.configured()){Button renew=btn(actions,refreshing?"Yenileniyor…":"Yenile",true,()->refresh(true),true);if(refreshing)renew.setEnabled(false);}space(page,9);
  ProductionOwnerAdapter.Counts pr=prodMetric(i);LinearLayout pc=card(page,CARD);text(pc,"Play · gerçek izinli kurulum ölçümü",19,FG,true);line(pc,"Son açılış kaydı",pr==null||pr.last==null?"—":clock(pr.last),"Bu uygulamadan sunucuya gelen en yeni kayıt (TSİ)",null);line(pc,"Son 2 dakikada açılış",pr==null||pr.opensNow==null?"—":number(pr.opensNow),"Her açılış ayrı sayılır",null);line(pc,"Bugün açılış (TSİ)",pr==null||pr.opensToday==null?"—":number(pr.opensToday),"Gece yarısından beri tüm açılışlar",null);line(pc,"Son 7 günde açılış",pr==null||pr.opens7==null?"—":number(pr.opens7),"Yeni uygulama sürümlerinden gelen açılış kayıtları",null);line(pc,"Son 2 dakikada telefon",qaVal(pr==null?null:pr.current),"Yakın zamanda sinyal veren kurulumlar; tam eşzamanlı kişi değil",null);line(pc,"Bugün farklı telefon (TSİ)",qaVal(pr==null?null:pr.today),"Bugün sinyal veren izinli kurulum",null);line(pc,"Son 7 günde farklı telefon",qaVal(pr==null?null:pr.total),"Saklanan izinli ölçüm; Google Play ilk edinim veya testçi toplamı değil",null);
  OwnerFirebaseAdapter.Counts qa=qaMetric(i);LinearLayout qc=card(page,CARD);text(qc,"Firebase QA · izinli kurulumlar",19,FG,true);line(qc,"Son 2 dakikada etkin",qaVal(qa==null?null:qa.current),"QA kurulumları, tüm Play kullanıcıları değil",null);line(qc,"Bugün farklı kurulumlar (TSİ)",qaVal(qa==null?null:qa.today),"QA ölçümü",null);line(qc,"Toplam kayıtlı kurulum",qaVal(qa==null?null:qa.total),"İzinli, saklanan QA kayıtları; yaşam boyu ilk edinim değil",null);
  LinearLayout c=card(page,CARD);text(c,"Harici canlı etkinlik",19,FG,true);JSONObject connected=liveMetric(p,"connected"),recent=liveMetric(p,"recent30");line(c,"Anlık bağlı kullanıcı",val(connected),connected==null?"Güncel eşzamanlı sunucu ölçümü yok.":"Uygulama sunucusu · eşzamanlı bağlantı",connected);line(c,"Son 30 dakikada aktif kullanıcı",val(recent),recent==null?"Güncel GA4 Realtime ölçümü yok.":"GA4 Realtime · eşzamanlı bağlantı sayısı değildir",recent);JSONObject today=liveMetric(p,"todayUnique");line(c,"Bugün toplam farklı kullanıcı",val(today),today==null?"TSİ 00.00’dan itibaren doğrulanmış güncel ölçüm yok.":"Uygulama sunucusu · TSİ 00.00’dan beri farklı kişiler",today);
  if(connected==null&&metric(p,"connected")!=null)metricLine(c,p,"connected","Son ölçülen eşzamanlı bağlantı","Arşiv ölçümü · şu an bağlı anlamına gelmez");if(recent==null&&metric(p,"recent30")!=null)metricLine(c,p,"recent30","Son kaydedilen 30 dakika","Arşiv ölçümü · canlı değildir");
  LinearLayout g=card(page,CARD);text(g,"Tarihli günlük ve tüm zamanlar",19,FG,true);metricLine(g,p,"dau","Son tarihli günlük aktif kullanıcı","En yeni yayımlanan günlük ölçüm · bugünün toplamı değildir");metricLine(g,p,"dauFinal","Kesin günlük aktif kullanıcı","Play Statistics · son kesin ölçüm");metricLine(g,p,"dad","Günlük aktif cihaz","Play Statistics · kişi sayısı değil");metricLine(g,p,"audience","Aktif kurulu kullanıcı tabanı","Play Statistics · son 30 günde etkin cihaz");metricLine(g,p,"firstTimeUsers","Toplam ilk kez edinen kullanıcı","Play Statistics · tüm zamanlar");
  LinearLayout t=card(page,CARD);text(t,"Kapalı test",19,FG,true);JSONObject enrolled=metric(p,"closedEnrolled"),cohort=metric(p,"cohortCount");line(t,"Kesin kayıtlı testçi",val(enrolled),enrolled==null?"Google Play kesin toplamı göstermiyor veya ölçüm yok.":"Play Console · kapalı test kaydı, aktif oturum değil",enrolled);line(t,"Doğrulanmış en az testçi",cohort==null?"—":val(cohort)+"+",cohort==null?"Play Console · alt sınır bilgisi yok.":"Play Console · alt sınır, kesin toplam değil.",cohort);metricLine(t,p,"cohortDays","Kesintisiz koşul günü","Play Console · 14 gün hedefi");text(t,"Test koşulunun sağlanması Google Play yayın onayını garanti etmez.",12,SUB,false);
 }
 private void openConsole(String pkg){String u=unlocked&&snap!=null?snap.consoleUrl(pkg):null;if(u==null)u="https://play.google.com/console";try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(u)));}catch(Exception e){msg("Tarayıcı açılamadı","Play Console’u tarayıcıda kendiniz açabilirsiniz.");}}
 private void metricLine(LinearLayout c,String p,String k,String title,String desc){JSONObject m=metric(p,k);line(c,title,val(m),m==null?desc+" · veri yok":desc,m);}
 private void line(LinearLayout c,String title,String value,String description,JSONObject m){LinearLayout r=row(c);LinearLayout left=col();text(left,title,13,FG,true);text(left,description,11,SUB,false);r.addView(left,new LinearLayout.LayoutParams(0,-2,1));TextView v=label(value,22,value.equals("—")?MUTED:ACC,true);v.setMaxWidth(dp(112));v.setSingleLine(true);v.setAutoSizeTextTypeUniformWithConfiguration(14,22,1,android.util.TypedValue.COMPLEX_UNIT_SP);r.addView(v,new LinearLayout.LayoutParams(-2,-2));if(m!=null){if(m.has("date"))text(c,"Ölçüm günü: "+m.optString("date"),11,BLUE,false);text(c,"Kaynak zamanı: "+formatted(m.optString("asOf")),11,BLUE,false);if(m.has("note"))text(c,m.optString("note"),11,SUB,false);}divider(c);}
 private void render(boolean preserve){int current=detail;int y=preserve&&scroll!=null?scroll.getScrollY():0;if(current==-1)buildDashboard();else if(current==-3)buildApplications();else if(current==-2)buildSettings();else buildDetails(current);if(preserve&&scroll!=null&&y>0){ScrollView keep=scroll;keep.post(()->keep.scrollTo(0,y));}}
 private void importMenu(){if(!unlocked){unlock(true);return;}new AlertDialog.Builder(this).setTitle("Özel ölçüm dosyası").setMessage("Güvenilir kaynaktan alınan JSON ölçüm raporunu içe aktar. Uygulama raporun içindeki ölçümleri otomatik doğrulamaz. Veriler cihazda şifreli saklanır.").setPositiveButton("JSON dosyası seç",(d,n)->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_LOCAL_ONLY,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);importPending=true;startActivityForResult(i,IMPORT);}).setNeutralButton("Metni yapıştır",(d,n)->{EditText e=new EditText(this);e.setMinLines(6);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(65536)});new AlertDialog.Builder(this).setTitle("JSON raporu").setView(e).setNegativeButton("Vazgeç",null).setPositiveButton("İncele",(x,y)->review(e.getText().toString())).show();}).setNegativeButton("Vazgeç",null).show();}
 private void review(String raw){try{Snapshot candidate=Snapshot.parse(raw);new AlertDialog.Builder(this).setTitle(candidate.fixture?"Test raporu · gerçek veri değil":"Özel raporu kaydet?").setMessage(candidate.knownApps()+" uygulama · "+formatted(candidate.captured.toString())+"\nBu rapor yerel olarak saklanır; içe aktarma ölçümlerin canlı olduğunu doğrulamaz.").setNegativeButton("Vazgeç",null).setPositiveButton("Kaydet",(d,w)->{try{if(!unlocked)throw new SecurityException();resetLive();vault.save(candidate);snap=candidate;dashboard();schedulePoll();}catch(Exception e){msg("Kaydedilemedi","Cihaz kilidini açıp tekrar deneyin.");}}).show();}catch(Exception e){msg("Geçersiz rapor","Dosya şeması, uygulama kimliği, sayı veya ölçüm zamanı güvenli biçimde doğrulanamadı.");}}
 @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==AUTH){authPending=false;if(result==RESULT_OK){unlocked=true;load();dashboard();restoreOwner();restoreProd();boolean importing=pendingExternalFile!=null;reviewExternal();if(!importing&&live.configured())refresh(false);schedulePoll();}else{lock();}}else if(r==IMPORT){importPending=false;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&unlocked)readFile(data.getData());}}
 private void settings(){detail=-2;buildSettings();}
 private void buildSettings(){base();header("Ayarlar","Bağlantı, veri kaynakları ve gizlilik");state(page);  LinearLayout sources=card(page,CARD);text(sources,"Veri kaynakları",19,FG,true);text(sources,"Google Play Console",15,BLUE,true);text(sources,"Kapalı test kaydı, günlük aktif kullanıcı, aktif kurulu taban ve ilk edinim ayrı ölçümlerdir. 12+ doğrulanmış en az kayıt anlamına gelir. Play verileri anlık değildir.",13,SUB,false);divider(sources);text(sources,"GA4 Realtime",15,BLUE,true);text(sources,"Son 30 dakikada etkin olan farklı kullanıcıları gösterir; tam eşzamanlı bağlantı değildir.",13,SUB,false);divider(sources);text(sources,"Uygulama sunucuları",15,BLUE,true);text(sources,"Anlık eşzamanlı bağlantılar yalnızca ölçüm yapan gerçek sunuculardan gelir.",13,SUB,false);
  LinearLayout privacy=card(page,CARD);text(privacy,"Sahip gizliliği",19,FG,true);text(privacy,"Özel ölçümler ve bağlantı bilgileri AndroidKeyStore ile şifreli saklanır. Cihaz kilidi zorunludur. Kilit açıldığında panel ekran görüntüsüne izin verir. Kilitli ekran ve gizli bağlantı bilgileri korunur.",13,SUB,false);if(unlocked){btn(privacy,"İçe aktar",false,this::importMenu,false);btn(privacy,"Kilitle",false,this::lock,false);btn(privacy,"Yerel raporu sil",false,()->new AlertDialog.Builder(this).setTitle("Yerel raporu sil?").setMessage("Yalnızca bu cihazdaki içe aktarılan rapor silinecek; Play Console değişmez.").setNegativeButton("Vazgeç",null).setPositiveButton("Sil",(d,i)->{try{resetLive();vault.clear();snap=null;dashboard();schedulePoll();}catch(Exception e){msg("Silinemedi","Yerel şifreli kayıt silinemedi.");}}).show(),false);}else btn(privacy,"Kilidi aç",true,()->unlock(true),false);
  space(page,3);buildProdCard();buildOwnerCard();btn(page,advanced?"Gelişmiş kaynakları gizle":"Gelişmiş · harici HTTPS raporu",false,()->{advanced=!advanced;settings();},false);if(!advanced)return;LinearLayout c=card(page,PANEL);text(c,"Harici HTTPS raporu (isteğe bağlı)",19,FG,true);text(c,statusTitle(),15,verifiedLink()?ACC:WARN,true);text(c,statusText(),12,SUB,false);if(unlocked&&live.configured()&&live.endpoint()!=null)text(c,live.endpoint(),11,BLUE,false);
  if(unlocked){LinearLayout a=row(c);btn(a,live.configured()?"Harici bağlantıyı düzenle":"Harici rapor kaynağı ekle",true,this::configureDialog,true);if(live.configured())btn(a,refreshing?"Yenileniyor…":"Bağlantıyı denetle",false,()->refresh(true),true);if(live.configured())btn(c,"Bağlantıyı kaldır",false,()->new AlertDialog.Builder(this).setTitle("Sunucu bağlantısı kaldırılsın mı?").setMessage("Yerel ölçüm kayıtları korunur. Sunucu bilgileri ve erişim anahtarı cihazdan kaldırılır.").setNegativeButton("Vazgeç",null).setPositiveButton("Kaldır",(x,y)->{try{resetLive();live.disconnect();settings();schedulePoll();}catch(Exception e){msg("Bağlantı kaldırılamadı","Güvenli kayıt silinemedi.");}}).show(),false);}else btn(c,"Kilidi aç",true,()->unlock(true),false);
 }
 private void clearProd(){if(prodFirebase!=null){try{prodFirebase.close();}catch(Exception ignored){}prodFirebase=null;}prodSigned=false;prodBusy=false;prodVerified=false;prodVerifiedElapsed=0;prodAttemptElapsed=-60000;prodCounts=Collections.emptyMap();prodStatus="Play ölçümleri için sahip girişi gerekli";}
 private void parkProd(){if(prodFirebase!=null){try{prodFirebase.closeForRecreation();}catch(Exception ignored){}prodFirebase=null;}prodSigned=false;prodBusy=false;prodVerified=false;prodVerifiedElapsed=0;prodAttemptElapsed=-60000;prodCounts=Collections.emptyMap();prodStatus="Play ölçümleri için sahip girişi gerekli";}
 private void buildProdCard(){LinearLayout c=card(page,PANEL);text(c,"Play canlı ölçüm bağlantısı",19,FG,true);text(c,prodStatus,14,prodLink()?ACC:WARN,true);text(c,"Ayrı üretim sunucusu. Google sahibi ve cihaz bütünlüğü doğrulanır. Yalnızca izin veren gerçek kurulumların ölçümü gösterilir. Google Play kesin kayıtlı testçi sayısı ayrıdır. Panel açıkken süresi geçmiş ölçüm kayıtları sınırlı olarak temizlenir; Spark otomatik sunucu TTL sağlamaz.",12,SUB,false);
  if(!unlocked){btn(c,"Kilidi aç",true,()->unlock(true),false);return;}if(!prodSigned){if(!prodBusy)googleButton(c,"Play için Google ile bağlan",this::prodLogin);}else{LinearLayout a=row(c);if(!prodBusy)btn(a,"Play yetkisini denetle",true,()->prodRefresh(true),true);btn(a,"Play çıkış",false,()->{clearProd();settings();},true);}}
 private ProductionOwnerConfig readProdConfig()throws Exception{try(InputStream in=getAssets().open("fk-prod-owner-google-services.json")){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] a=new byte[2048];for(int n;(n=in.read(a))!=-1;){if(b.size()+n>131072)throw new IOException();b.write(a,0,n);}return ProductionOwnerConfig.parse(new String(b.toByteArray(),StandardCharsets.UTF_8),readOwnerConfig());}}
 private void restoreProd(){if(!unlocked||prodFirebase!=null)return;try{prodFirebase=new ProductionOwnerAdapter(this,readProdConfig(),null);prodFirebase.onLocalUnlock();if(prodFirebase.hasSavedSession()){prodSigned=true;prodRefresh(false);}else clearProd();}catch(Exception e){clearProd();}}
 private void prodLogin(){if(!unlocked||prodBusy)return;EditText email=new EditText(this);email.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);email.setSingleLine(true);email.setHint("Onaylanan Google sahibi e-posta adresi");
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Özel Play sahibi girişi").setMessage("Ayrı Play ölçüm projesi için Google hesabınızı seçin. Önceki QA bağlantınız korunur. Şifre istemiyoruz.").setView(email).setNegativeButton("Vazgeç",null).setPositiveButton("Google ile devam et",null).create();d.show();if(d.getWindow()!=null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);styleGoogleButton(d.getButton(AlertDialog.BUTTON_POSITIVE),"Google ile devam et","Google ile devam et");d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String owner=email.getText().toString().trim();if(!owner.matches("[^\\s@]+@[^\\s@]+[.][^\\s@]+")){email.setError("Geçerli adres yazın");return;}email.setText("");d.dismiss();startProd(owner);});d.setOnDismissListener(x->email.setText(""));}
 private void startProd(String email){if(!unlocked)return;clearProd();try{prodFirebase=new ProductionOwnerAdapter(this,readProdConfig(),email);prodFirebase.onLocalUnlock();prodBusy=true;prodStatus="Google hesap seçimi bekleniyor";settings();prodFirebase.signIn((signed,pending,info)->{if(!unlocked)return;prodBusy=false;prodSigned=signed;prodStatus=info;if(signed)prodRefresh(false);else render(true);});}catch(Exception e){clearProd();prodStatus="Play için doğrulanmış SDK yapılandırması bulunamadı";settings();}}
 private void prodRefresh(boolean manual){if(qaDemo){prodVerifiedWall=System.currentTimeMillis();render(true);return;}if(!unlocked||prodFirebase==null||!prodSigned||prodBusy)return;long elapsed=SystemClock.elapsedRealtime();if(elapsed-prodAttemptElapsed<55000){if(manual)Toast.makeText(this,"Az önce yenilendi; "+Math.max(1,(55000-(elapsed-prodAttemptElapsed))/1000)+" sn sonra yeniden deneyin",Toast.LENGTH_SHORT).show();return;}prodAttemptElapsed=elapsed;prodBusy=true;prodStatus="Play cihaz ve sahip yetkisi denetleniyor";render(true);
  prodFirebase.refreshPlay((counts,verified,info)->{if(!unlocked)return;prodBusy=false;prodStatus=info;prodVerified=verified;prodVerifiedElapsed=verified?SystemClock.elapsedRealtime():0;if(verified)prodVerifiedWall=System.currentTimeMillis();prodCounts=verified?counts:Collections.emptyMap();if(foreground)render(true);schedulePoll();});}
 private void clearOwner(){if(ownerFirebase!=null){try{ownerFirebase.close();}catch(Exception ignored){}ownerFirebase=null;}ownerSigned=false;ownerBusy=false;ownerVerified=false;ownerVerifiedElapsed=0;ownerAttemptElapsed=-60000;qaCounts=Collections.emptyMap();ownerStatus="Firebase sahibi ile Google girişi gerekli";}
 private void parkOwner(){if(ownerFirebase!=null){try{ownerFirebase.closeForRecreation();}catch(Exception ignored){}ownerFirebase=null;}ownerSigned=false;ownerBusy=false;ownerVerified=false;ownerVerifiedElapsed=0;ownerAttemptElapsed=-60000;qaCounts=Collections.emptyMap();ownerStatus="Firebase sahibi ile Google girişi gerekli";}
 private void buildOwnerCard(){LinearLayout c=card(page,PANEL);text(c,"QA Firebase bağlantısı",19,FG,true);text(c,ownerStatus,14,qaLink()?ACC:WARN,true);text(c,"Ücretsiz güvenli sunucu. Google hesabı doğrulanır; yalnızca yetkilendirilmiş sahip QA kayıtlarını okuyabilir. QA izinli kurulum ölçümleri, gerçek Play testçi veya tüm canlı kullanıcı toplamı değildir.",12,SUB,false);
   if(!unlocked){btn(c,"Kilidi aç",true,()->unlock(true),false);return;}
   if(!ownerSigned){if(!ownerBusy)googleButton(c,"Google ile bağlan",this::ownerLogin);}
   else{LinearLayout a=row(c);if(!ownerBusy)btn(a,"Firebase yetkisini denetle",true,()->ownerRefresh(true),true);btn(a,"Çıkış yap",false,()->{clearOwner();settings();},true);}
   if(qaLink()){divider(c);text(c,"QA ölçümleri özet ekranında. Ölçüm yapılmamış uygulamalarda sayı gösterilmez.",12,ACC,true);btn(c,"Özet ekranına dön",false,this::dashboard,false);}
 }
 private void ownerLogin(){if(!unlocked||ownerBusy)return;EditText email=new EditText(this);email.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);email.setSingleLine(true);email.setHint("Onaylanan Google sahibi e-posta adresi");
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Özel Google sahibi girişi").setMessage("Firebase için onayladığınız Google hesabını yazın. Şifre istemiyoruz; Google hesap seçimi açılacak. E-posta uygulamanın kaynak koduna kaydedilmez.").setView(email).setNegativeButton("Vazgeç",null).setPositiveButton("Google ile devam et",null).create();d.show();if(d.getWindow()!=null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);styleGoogleButton(d.getButton(AlertDialog.BUTTON_POSITIVE),"Google ile devam et","Google ile devam et");d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String owner=email.getText().toString().trim();if(!owner.matches("[^\\s@]+@[^\\s@]+[.][^\\s@]+")){email.setError("Geçerli adres yazın");return;}email.setText("");d.dismiss();startOwner(owner);});d.setOnDismissListener(x->email.setText(""));
 }
 private OwnerConfig readOwnerConfig()throws Exception{try(InputStream in=getAssets().open("fk-owner-google-services.json")){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] a=new byte[2048];for(int n;(n=in.read(a))!=-1;){if(b.size()+n>131072)throw new IOException();b.write(a,0,n);}return OwnerConfig.parse(new String(b.toByteArray(),StandardCharsets.UTF_8));}}
 private void restoreOwner(){if(!unlocked||ownerFirebase!=null)return;try{ownerFirebase=new OwnerFirebaseAdapter(this,readOwnerConfig(),null);ownerFirebase.onLocalUnlock();if(ownerFirebase.hasSavedSession()){ownerSigned=true;ownerRefresh(false);}else clearOwner();}catch(Exception e){clearOwner();}}
 private void startOwner(String owner){if(!unlocked)return;clearOwner();try{OwnerConfig config=readOwnerConfig();ownerFirebase=new OwnerFirebaseAdapter(this,config,owner);ownerFirebase.onLocalUnlock();ownerBusy=true;ownerStatus="Google hesap seçimi bekleniyor";settings();ownerFirebase.signIn((signed,pending,info)->{if(!unlocked)return;ownerBusy=false;ownerSigned=signed;ownerStatus=info;if(signed)ownerRefresh(false);else render(true);});}
  catch(Exception e){clearOwner();ownerStatus="Doğrulanmış Firebase yapılandırması bulunamadı";settings();}}
 private void ownerRefresh(boolean manual){if(!unlocked||ownerFirebase==null||!ownerSigned||ownerBusy)return;
  long elapsed=SystemClock.elapsedRealtime();if(elapsed-ownerAttemptElapsed<55000){if(manual)msg("Yenileme","Bir dakika sonra tekrar deneyebilirsiniz.");return;}ownerAttemptElapsed=elapsed;ownerBusy=true;ownerStatus="Güvenli Firebase sahip yetkisi denetleniyor";render(true);
  ownerFirebase.refreshQA((counts,verified,info)->{if(!unlocked)return;ownerBusy=false;ownerStatus=info;ownerVerified=verified;ownerVerifiedElapsed=verified?SystemClock.elapsedRealtime():0;qaCounts=verified?counts:Collections.emptyMap();if(foreground)render(true);schedulePoll();});}
 private void configureDialog(){if(!unlocked){unlock(true);return;}LinearLayout inputs=col();inputs.setPadding(dp(20),dp(8),dp(20),dp(4));text(inputs,"Yetkili HTTPS rapor adresi",13,FG,true);EditText url=new EditText(this);url.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);url.setSingleLine(true);url.setHint("https://…/v1/snapshot");if(live.endpoint()!=null)url.setText(live.endpoint());inputs.addView(url,new LinearLayout.LayoutParams(-1,-2));space(inputs,10);text(inputs,"Erişim anahtarı",13,FG,true);EditText key=new EditText(this);key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);key.setSingleLine(true);key.setHint("Panele ait gizli erişim anahtarı");inputs.addView(key,new LinearLayout.LayoutParams(-1,-2));text(inputs,"Anahtar yalnızca bu cihazda şifrelenir. Doğrulanmış sunucu olmadan değer üretilmez.",12,SUB,false);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Sunucu bağlantısı").setView(inputs).setNegativeButton("Vazgeç",null).setPositiveButton("Kaydet ve dene",null).create();d.show();if(d.getWindow()!=null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{if(!unlocked)throw new SecurityException();live.configure(url.getText().toString().trim(),key.getText().toString().trim());key.setText("");resetLive();d.dismiss();settings();refresh(true);}catch(Exception e){key.setError("HTTPS adresini ve erişim anahtarını kontrol edin.");}});d.setOnDismissListener(x->key.setText(""));
 }
 @Override public void onBackPressed(){if(detail>=0)applications();else if(detail!=-1)dashboard();else super.onBackPressed();}
}
