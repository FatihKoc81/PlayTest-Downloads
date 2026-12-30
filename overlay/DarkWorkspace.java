package com.fatihkoc.testersqajournal;

import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.text.InputType;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.LocalDate;
import java.util.*;
import static com.fatihkoc.testersqajournal.Teams.*;

/** Native dark application/home and 16-day personal QA pack views. */
final class DarkWorkspace {
 static final int BG=0xff1c2426,CARD=0xff15191c,EDGE=0xff303a40,FG=0xfff6f7f8,SUB=0xffa0adb8,FADE=0xff67747e;
 static final int BLUE=0xff5362ff,PURPLE=0xff6538ff,GREEN=0xff50d998;
 final MainActivity a; final TeamHub h; final PackPlan plan;
 DarkWorkspace(TeamHub _h){h=_h;a=h.a;plan=new PackPlan(a);}
 int d(int n){return a.dp(n);} String q(String x,String y){return a.q(x,y);}
 LinearLayout.LayoutParams lp(int w,int he){return new LinearLayout.LayoutParams(w<0?w:d(w),he<0?he:d(he));}
 GradientDrawable color(int c,int radius){return a.bg(c,radius);}
 GradientDrawable edge(int c,int radius,int stroke){return a.outline(c,radius,stroke);}
 GradientDrawable grad(int a,int b,int radius){GradientDrawable x=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});x.setCornerRadius(d(radius));return x;}
 void click(View v,String desc,Runnable go){v.setContentDescription(desc);v.setFocusable(true);v.setClickable(true);v.setOnClickListener(w->go.run());}
 TextView word(String s,int sp,int ink,boolean bold){TextView t=new TextView(a);t.setText(s);t.setTextSize(sp);t.setTextColor(ink);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));t.setIncludeFontPadding(false);return t;}
 TextView label(LinearLayout p,String s,int sp,int ink,boolean bold,int space){TextView t=word(s,sp,ink,bold);LinearLayout.LayoutParams z=lp(-1,-2);z.bottomMargin=d(space);p.addView(t,z);return t;}
 TextView one(LinearLayout p,String s,int sp,int ink,boolean bold){TextView t=label(p,s,sp,ink,bold,0);t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);return t;}
 LinearLayout row(){LinearLayout x=new LinearLayout(a);x.setGravity(Gravity.CENTER_VERTICAL);return x;}
 LinearLayout fill(LinearLayout x){LinearLayout w=a.vertical();x.addView(w,new LinearLayout.LayoutParams(0,-2,1));return w;}
 void gap(LinearLayout p,int h){p.addView(new View(a),lp(-1,h));}
 LinearLayout card(LinearLayout p,int height,int margin){LinearLayout c=a.vertical();c.setBackground(edge(CARD,12,EDGE));LinearLayout.LayoutParams x=lp(-1,height);x.bottomMargin=d(margin);p.addView(c,x);return c;}
 TextView action(LinearLayout p,String text,int fill,int ink,Runnable r){TextView b=word(text,15,ink,true);b.setGravity(Gravity.CENTER);b.setMinHeight(d(48));b.setPadding(d(10),d(10),d(10),d(10));b.setBackground(color(fill,13));click(b,text,r);LinearLayout.LayoutParams l=lp(-1,48);l.topMargin=d(7);p.addView(b,l);return b;}
 int reviewCount(){if(h.t==null)return -1;int c=0;for(JSONObject p:list(h.t.items))if(!h.t.hidden(p)&&h.t.me.equals(p.optString("b"))&&"wait".equals(status(p)))c++;return c;}
 int requestCount(){if(h.t==null)return -1;int c=0;for(JSONObject r:h.t.sorted()){if(!own(r,h.t.me))continue;JSONObject req=r.optJSONObject("reqs");if(req!=null)c+=req.length();}return c;}
 int points(){try{return a.qa().points();}catch(Exception unavailable){return -1;}}
 void header(String title,Runnable reload){
    LinearLayout bar=row();bar.setPadding(d(16),d(13),d(16),d(11));
    LinearLayout.LayoutParams bl=lp(-1,67);a.headerHost.addView(bar,bl);
    TextView name=word(title,30,FG,true);name.setSingleLine(true);name.setAutoSizeTextTypeUniformWithConfiguration(21,30,1,android.util.TypedValue.COMPLEX_UNIT_SP);bar.addView(name,new LinearLayout.LayoutParams(0,-1,1));name.setGravity(Gravity.CENTER_VERTICAL);
    int reviews=reviewCount(),requests=requestCount(),pending=reviews<0||requests<0?-1:reviews+requests;
    Bell icon=new Bell(pending);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);click(icon,q("Bildirimler","Notifications")+(pending<0?" · "+q("Veri yok","Unavailable"):pending>0?" · "+pending+" "+q("bekleyen","pending"):" · 0"),this::notifications);
    bar.addView(icon,lp(42,44));
    int p=points();
    TextView coin=word("✦  "+(p<0?"—":String.valueOf(p))+" Nova",16,FG,true);coin.setGravity(Gravity.CENTER);coin.setTextColor(FG);coin.setPadding(d(10),0,d(10),0);coin.setBackground(edge(0xff292b2d,22,0xff414346));
    LinearLayout.LayoutParams cp=lp(-2,39);cp.leftMargin=d(4);bar.addView(coin,cp);click(coin,q("Kişisel Nova","Personal Nova")+": "+(p<0?"—":p),a::qaHome);
 }
 void notifications(){
    int rev=reviewCount(),req=requestCount();
    new AlertDialog.Builder(a).setTitle(q("Bildirimler","Notifications"))
       .setItems(new String[]{q("İnceleme bekleyen QA raporları","QA reports for review")+" · "+(rev<0?"—":rev),q("Ekip katılım istekleri","Team join requests")+" · "+(req<0?"—":req),q("Davet veya dosya al","Import invitation or file")},(dlg,n)->{if(n==0)h.init(()->h.all(1));else if(n==1)h.groups();else h.inbox();})
       .setNegativeButton(q("Kapat","Close"),null).show();
 }
 void teams(){
    a.base("teams");header(q("Karşılıklı Test","Peer testing"),this::teams);
    a.page.setPadding(d(16),d(5),d(16),d(20));
    int due=0,complete=0,activeTeams=0;
    for(JSONObject r:h.t.sorted())if(active(r,h.t.me)){
      activeTeams++;
      for(JSONObject u:h.t.targets(r)){
       String id=pid(u);int day=h.t.day(r,id);
       if(!id.equals(h.t.me)&&day>=1&&day<=Teams.DAYS){JSONObject proof=h.t.get(r,h.t.me,id,day);if(proof==null||"redo".equals(status(proof)))due++;else if("ok".equals(status(proof)))complete++;}
      }
    }
    LinearLayout top=card(a.page,-2,12);top.setBackground(grad(0xff222b68,0xff36224f,18));top.setPadding(d(16),d(14),d(16),d(15));
    label(top,q("Bugünkü testlerin","Your tests today"),21,FG,true,10);
    LinearLayout stats=row();top.addView(stats,lp(-1,-2));
    for(String[] val:new String[][]{{String.valueOf(due),q("Bekleyen","To test")},{String.valueOf(complete),q("Onaylı","Approved")},{String.valueOf(activeTeams),q("Ekip","Teams")}}){LinearLayout w=fill(stats);w.setGravity(Gravity.CENTER);TextView n=label(w,val[0],26,FG,true,4);n.setGravity(Gravity.CENTER);TextView name=label(w,val[1],12,SUB,false,0);name.setGravity(Gravity.CENTER);}
    action(top,q("Günlük testleri aç","Open daily tests"),BLUE,FG,()->h.all(0));
    LinearLayout routes=card(a.page,-2,12);routes.setPadding(d(12),d(12),d(12),d(12));label(routes,q("Yeni test başlat","Start a new test"),18,FG,true,8);
    action(routes,q("↔  Teke tek test","↔  One-to-one test"),BLUE,FG,()->h.form(2,null,-1));
    action(routes,q("✦  Nova ile test","✦  Test with Nova"),0xff303344,FG,h::pointsPage);
    action(routes,q("＋  Grup oluştur","＋  Create a group"),0xff303344,FG,()->h.form(13,null,-1));
    action(routes,q("Davet veya kanıt al","Import invitation or proof"),0xff303344,FG,h::inbox);
    label(a.page,q("Test ekiplerim","My test teams"),18,FG,true,9);
    if(h.t.rooms.length()==0){LinearLayout empty=card(a.page,-2,12);empty.setPadding(d(15),d(15),d(15),d(15));label(empty,q("Henüz bir ekibin yok","You have no teams yet"),17,FG,true,5);label(empty,q("Gerçek bir geliştiricinin davetini içe aktar veya kendi ekibini oluştur.","Import a real developer invitation or create your team."),13,SUB,false,0);}
    for(JSONObject r:h.t.sorted()){
      LinearLayout c=card(a.page,-2,8);c.setPadding(d(14),d(14),d(14),d(14));LinearLayout line=row();c.addView(line,lp(-1,-2));LinearLayout w=fill(line);label(w,r.optString("name"),17,FG,true,5);int requests=r.optJSONObject("reqs").length();label(w,r.has("joining")?q("Liste onayı bekliyor","Roster approval pending"):h.mode(r)+" · "+size(r)+"/"+r.optInt("cap")+q(" kişi"," people"),13,SUB,false,0);TextView arrow=word(requests>0?requests+" ›":"›",20,GREEN,true);line.addView(arrow,lp(-2,-2));click(c,r.optString("name"),()->h.room(r));
    }
    action(a.page,q("FK Game test grubu · 8 uygulama","FK Game test group · 8 apps"),0xff303344,FG,h::ownerGroup);
    action(a.page,q("İnceleme bekleyen kanıtlar","Proofs awaiting review")+" · "+reviewCount(),0xff303344,FG,()->h.all(1));
    action(a.page,q("Rapor ve onay geçmişi","Report and approval history"),0xff303344,FG,()->h.all(3));
    label(a.page,q("Sayılar yalnızca bu cihazdaki imzalı ekip dosyaları ve gerçek QA kayıtlarını gösterir. Google Play testçi veya katılım sayısı değildir.","Counts show only signed team files and genuine QA records on this device, not Google Play tester or enrollment counts."),12,SUB,false,6);
 }
 void home(){
    a.base("home");
    // Compact pinned own-app header: one card replaces the redundant title/subtitle/section.
    a.headerHost.setPadding(d(16),d(7),d(16),d(10));
    ownAppCard();
    a.page.setPadding(d(16),0,d(16),d(20));
    LinearLayout add=row();add.setPadding(d(8),d(6),d(10),d(6));GradientDrawable dash=color(BG,13);dash.setStroke(d(1),0xff435056,d(7),d(5));add.setBackground(dash);a.page.addView(add,lp(-1,88));
    FrameLayout plus=new FrameLayout(a);plus.setBackground(color(0xff252e31,15));Glyph pg=new Glyph(1,FADE);plus.addView(pg,new FrameLayout.LayoutParams(-1,-1));add.addView(plus,lp(70,70));
    LinearLayout w=fill(add);w.setPadding(d(11),0,d(5),0);TextView addName=label(w,q("Uygulamanı ekle","Add your app"),17,FG,true,6);TextView addSub=label(w,q("Gerçek kişilerle test isteği","Request genuine testers"),13,SUB,false,0);addName.setMaxLines(2);addSub.setMaxLines(2);add.addView(new Glyph(2,FADE),lp(22,28));click(add,q("Uygulamanı ekle","Add your app"),()->h.chooseMode(-1));
    gap(a.page,10);
    LinearLayout catalog=a.vertical();a.page.addView(catalog,lp(-1,-2));
    for(int i=0;i<AppDirectory.NAMES.length;i++)homeCard(catalog,i);
    gap(a.page,8);label(a.page,q("Kısayollar","Quick access"),15,SUB,true,4);
    action(a.page,q("FK Game grubu ›","FK Game group ›"),0xff293338,FG,h::ownerGroup);
    action(a.page,q("Davet veya kanıt al","Import invitation or proof"),0xff293338,FG,h::inbox);
    action(a.page,q("Nova ile test ve ekip cüzdanı","Nova tests and team wallet"),0xff293338,FG,()->h.init(h::wallet));
    action(a.page,q("Kişisel günlük","Personal journal"),0xff293338,FG,a::tests);
    action(a.page,q("Hızlı QA oturumu","Quick QA session"),0xff293338,FG,()->a.testAppFromHome(0));
    action(a.page,q("Görevler ve QA kayıtları","Tasks and QA records"),0xff293338,FG,a::qaHome);
    TextView disclaimer=label(a.page,q("20 Nova yalnızca özgün gerçek sonuç kaydına verilir. Kurulum, puanlama, yorum veya Play katılımı Nova kazandırmaz. Testçi sayısı yalnızca bu cihazdaki onaylı ekip raporlarından bilinir; Play sayısı değildir.","20 Nova are for a distinct genuine result only. No Nova for installs, ratings, reviews or Play enrollment. Tester counts reflect approved team reports on this device, not Play."),12,SUB,false,0);disclaimer.setPadding(d(2),d(10),0,0);
 }
 int savedOwnApp(){
    int chosen=a.getSharedPreferences("home_own_app_v1",android.content.Context.MODE_PRIVATE).getInt("index",-1);
    if(chosen>=0&&chosen<AppDirectory.PACKAGES.length)return chosen;
    if(h.t!=null)for(JSONObject r:h.t.sorted()){
      if(!active(r,h.t.me)||bounty(r)&&!own(r,h.t.me))continue;
      JSONObject m=member(r,h.t.me);if(m==null)continue;
      int i=Arrays.asList(AppDirectory.PACKAGES).indexOf(m.optString("pkg"));if(i>=0&&activeOwnTeam(i)!=null)return i;
    }
    return -1;
 }
 JSONObject activeOwnTeam(int index){
    if(h.t==null||index<0||index>=AppDirectory.PACKAGES.length)return null;
    String pkg=AppDirectory.PACKAGES[index];JSONObject best=null;int bestSince=Integer.MIN_VALUE;
    for(JSONObject r:h.t.sorted()){
      if(!active(r,h.t.me)||bounty(r)&&!own(r,h.t.me))continue;
      JSONObject m=member(r,h.t.me);if(m==null||!pkg.equals(m.optString("pkg")))continue;
      int latest=m.optInt("since",0);boolean current=latest<=h.t.today&&h.t.today-latest<Teams.DAYS;
      for(JSONObject peer:list(r.optJSONObject("users"))){String id=pid(peer);if(!assigned(r,id,h.t.me))continue;
        int day=h.t.day(r,id);if(day>=1&&day<=Teams.DAYS){current=true;latest=Math.max(latest,peer.optInt("since",0));}}
      if(current&&latest>bestSince){best=r;bestSince=latest;}
    }
    return best;
 }
 int ownApproved(JSONObject r){
   if(h.t==null||r==null)return -1;
   Set<String> reporters=new HashSet<>();
   for(JSONObject peer:list(r.optJSONObject("users"))){String id=pid(peer);if(!assigned(r,id,h.t.me))continue;
     int today=h.t.day(r,id);if(today<1||today>Teams.DAYS)continue;
     for(int day=1;day<=today;day++){JSONObject report=h.t.get(r,id,h.t.me,day);if(report!=null&&!h.t.hidden(report)&&"ok".equals(status(report))){reporters.add(id);break;}}
   }
   return reporters.size();
 }
 void chooseOwnApp(){
    new AlertDialog.Builder(a).setTitle(q("Uygulamanı seç","Choose your app")).setItems(AppDirectory.NAMES,(dlg,i)->{
      a.getSharedPreferences("home_own_app_v1",android.content.Context.MODE_PRIVATE).edit().putInt("index",i).apply();home();
    }).setNegativeButton(q("Vazgeç","Cancel"),null).show();
 }
 void ownAppCard(){
    int i=savedOwnApp();JSONObject team=activeOwnTeam(i);int approved=ownApproved(team);int target=team==null?-1:team.optInt("cap",0)-1;if(target<1){approved=-1;target=-1;}
    // Fixed header preserves notification and balance access when the catalog scrolls.
    LinearLayout card=card(a.headerHost,-2,0);card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);
    card.setPadding(d(10),d(10),d(10),d(10));card.setMinimumHeight(d(116));card.setBackground(edge(CARD,17,EDGE));
    LinearLayout main=a.vertical();main.setGravity(Gravity.CENTER_VERTICAL);card.addView(main,new LinearLayout.LayoutParams(0,-2,1));
    // Keep app-open and app-selection actions distinct, independent of the right controls.
    LinearLayout primary=row();primary.setGravity(Gravity.CENTER_VERTICAL);main.addView(primary,lp(-1,-2));
    if(i>=0)a.badge(primary,i,52);else{FrameLayout plus=new FrameLayout(a);plus.setBackground(color(0xff252e31,13));plus.addView(new Glyph(1,FADE),new FrameLayout.LayoutParams(-1,-1));primary.addView(plus,lp(52,52));}
    LinearLayout details=fill(primary);details.setPadding(d(9),0,d(5),0);
    TextView heading=label(details,i<0?q("Uygulamanı seç","Choose your app"):AppDirectory.NAMES[i],17,FG,true,6);heading.setMaxLines(2);heading.setEllipsize(TextUtils.TruncateAt.END);
    meter(details,approved<0?0:approved,target<1?1:target,GREEN,0xff303b38);
    String count=approved<0?q("— / — testçi","— / — testers"):approved+" / "+target+" "+q("testçi","testers");
    TextView measure=label(details,count,13,approved<0?SUB:GREEN,true,3);measure.setPadding(0,d(4),0,0);
    String caption=team==null?q("Aktif ekip verisi yok","No active team data"):q("Yerel onaylı QA · ","Local approved QA · ")+team.optString("name");TextView hint=label(details,caption,10,SUB,false,0);hint.setMaxLines(2);hint.setEllipsize(TextUtils.TruncateAt.END);
    final JSONObject openTeam=team;
    click(primary,i<0?q("Uygulamanı seç","Choose your app"):q("Uygulamam · ","My app · ")+AppDirectory.NAMES[i],i<0?this::chooseOwnApp:openTeam!=null?()->h.room(openTeam):()->a.appDetail(i));
    LinearLayout selectRow=row();selectRow.setGravity(Gravity.CENTER_VERTICAL);selectRow.setPadding(0,d(4),d(5),0);main.addView(selectRow,lp(-1,43));
    TextView select=word(q("Uygulama seç","Choose app"),12,0xffc7b7ff,true);select.setGravity(Gravity.CENTER);
    select.setBackground(edge(0xff242332,10,0xff3b354b));select.setSingleLine(true);select.setPadding(d(8),0,d(8),0);
    selectRow.addView(select,lp(-1,38));click(select,q("Uygulama seç","Choose app"),this::chooseOwnApp);
    // Notification above personal Nova, contained by the same surrounding card, not separate header.
    LinearLayout right=a.vertical();right.setGravity(Gravity.CENTER);right.setPadding(d(8),0,0,0);
    card.addView(right,lp(85,-2));
    int reviews=reviewCount(),requests=requestCount(),pending=reviews<0||requests<0?-1:reviews+requests;
    FrameLayout bellSlot=new FrameLayout(a);bellSlot.setBackground(edge(0xff252e31,12,0xff364147));right.addView(bellSlot,lp(48,48));
    Bell icon=new Bell(pending);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);bellSlot.addView(icon,new FrameLayout.LayoutParams(-1,-1));
    click(icon,q("Bildirimler","Notifications")+(pending<0?" · "+q("Veri yok","Unavailable"):pending>0?" · "+pending+" "+q("bekleyen","pending"):" · 0"),this::notifications);
    int points=points();TextView coin=word("✦  "+(points<0?"—":String.valueOf(points))+" Nova",13,FG,true);coin.setGravity(Gravity.CENTER);coin.setSingleLine(true);
    coin.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);coin.setPadding(d(4),0,d(4),0);coin.setBackground(edge(0xff292b2d,14,0xff414346));
    LinearLayout.LayoutParams cp=lp(-1,42);cp.topMargin=d(7);right.addView(coin,cp);
    click(coin,q("Kişisel Nova","Personal Nova")+": "+(points<0?"—":points),a::qaHome);
 }
 void homeCard(LinearLayout p,int i){
    LinearLayout c=card(p,93,7);c.setGravity(Gravity.CENTER_VERTICAL);c.setOrientation(LinearLayout.HORIZONTAL);c.setPadding(d(8),d(7),d(9),d(7));
    a.badge(c,i,68);LinearLayout words=fill(c);words.setPadding(d(10),0,d(4),0);
    TextView name=label(words,AppDirectory.NAMES[i],17,FG,true,0);name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);
    TextView dev=one(words,"FK Game",13,SUB,false);dev.setPadding(0,d(3),0,0);
    int n=PackPlan.reportedTesters(h.t,AppDirectory.PACKAGES[i]);
    TextView award=one(words,"+20 "+"Nova",12,0xffc7b7ff,true);award.setPadding(0,d(3),0,0);
    LinearLayout bottom=row();bottom.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
    TextView testers=word(q("Testçi:","Testers:")+"\n"+(n<0?"—":String.valueOf(n)),11,SUB,true);testers.setGravity(Gravity.CENTER);testers.setMaxLines(2);testers.setContentDescription((n<0?q("Testçi: —","Testers: —"):q("Kayıtlı testçi: ","Recorded testers: ")+n));bottom.addView(testers,lp(44,40));
    TextView test=word(q("Test et","Test"),14,FG,true);test.setGravity(Gravity.CENTER);test.setBackground(color(0xff252e35,11));bottom.addView(test,lp(65,57));c.addView(bottom,lp(109,57));
    click(c,q("Uygulama ayrıntıları · ","App details · ")+AppDirectory.NAMES[i],()->a.appDetail(i));
    click(test,q("Test et · ","Test · ")+AppDirectory.NAMES[i],()->a.testAppFromHome(i));
 }
 void packs(boolean mine){
    a.base("packs");header(q("Paketler","Packs"),()->packs(mine));a.page.setPadding(d(16),d(8),d(16),d(20));
    LinearLayout segment=row();segment.setPadding(d(4),d(4),d(4),d(4));segment.setBackground(color(CARD,15));a.page.addView(segment,lp(-1,52));
    for(int i=0;i<2;i++){final boolean m=i==1;TextView b=word(m?q("Paketlerim","My packs"):q("Mevcut","Available"),16,m==mine?FG:SUB,true);b.setGravity(Gravity.CENTER);b.setBackground(color(m==mine?0xff6030f6:CARD,12));segment.addView(b,new LinearLayout.LayoutParams(0,-1,1));click(b,b.getText().toString(),()->packs(m));}
    gap(a.page,21);
    boolean started=plan.start()!=null;
    label(a.page,mine?q("●  Yerel paketlerim","●  My local packs"):q("●  Mevcut QA paketleri","●  Available QA packs"),14,SUB,true,10);
    if(!mine||started)packCard(started);
    else{LinearLayout empty=card(a.page,-2,10);empty.setPadding(d(14),d(14),d(14),d(14));label(empty,q("Henüz başlamış paket yok","No started pack yet"),18,FG,true,6);label(empty,q("FK Game QA paketini başlatıp gerçek günlük raporlarla ilerleyebilirsin.","Start the FK Game QA pack and progress with genuine daily reports."),14,SUB,false,9);action(empty,q("Mevcut paketleri gör","Browse available packs"),PURPLE,FG,()->packs(false));}
    if(mine&&h.t!=null&&!h.t.sorted().isEmpty()){gap(a.page,10);label(a.page,q("İmzalı ekipler","Signed teams"),15,SUB,true,7);for(JSONObject r:h.t.sorted())teamCard(r);}
    gap(a.page,4);
    action(a.page,q("FK Game · 8 uygulama","FK Game · 8 apps"),0xff293338,FG,h::ownerGroup);
    action(a.page,q("Ekip kur veya davet al","Create team or import invitation"),0xff293338,FG,h::groups);
    action(a.page,q("QA kayıtları ve Nova","QA records and Nova"),0xff293338,FG,a::qaHome);
    label(a.page,q("16 gün = 14+2 kişisel QA planı. Google Play'in 14 günlük kapalı test sürecinden ayrıdır. Yalnız kaydedilen gerçek testler ilerleme sağlar.","16 days = a personal 14+2 QA plan, separate from Google Play's 14-day closed-test requirement. Only genuine recorded tests advance it."),12,SUB,false,0);
 }
 void packCard(boolean started){
    LinearLayout c=a.vertical();c.setBackground(grad(0xff5b27ff,0xff53338e,21));c.setPadding(d(15),d(15),d(15),d(13));LinearLayout.LayoutParams cp=lp(-1,-2);cp.bottomMargin=d(15);a.page.addView(c,cp);
    LinearLayout top=row();c.addView(top,lp(-1,-2));LinearLayout w=fill(top);TextView status=one(w,started?(plan.ended()?q("●  PLAN SONA ERDİ","●  PLAN ENDED"):q("●  TEST DEVAM EDİYOR","●  TEST IN PROGRESS")):q("●  BAŞLAMAYA HAZIR","●  READY TO START"),11,0xff94f7c1,true);status.setLetterSpacing(.05f);
    one(w,q("FK Game QA","FK Game QA"),24,FG,true);
    LinearLayout day=a.vertical();day.setGravity(Gravity.END);TextView dt=word(started?(plan.ended()?"16/16":q("Gün ","Day ")+plan.selectedToday()):"8",22,FG,true);day.addView(dt,lp(-2,-2));TextView unit=word(started?q("16 gün (14+2)","16 days (14+2)"):q("uygulama","apps"),12,0xffe0d9ff,false);day.addView(unit,lp(-2,-2));top.addView(day,lp(-2,-2));
    gap(c,14);
    mosaic(c,AppDirectory.PACKAGES);
    gap(c,15);
    boolean[][] evidence=plan.evidence();int actual=PackPlan.total(evidence),total=PackPlan.DAYS*AppDirectory.PACKAGES.length;
    meter(c,actual,total,0xffd7c0ff,0x55ffffff);
    label(c,actual+" / "+total+" "+q("yerel uygulama-gün","local app-days")+"  ·  %"+(actual*100/total),13,0xffe7dbff,false,8);
    TextView footer=action(c,started?q("Detayları gör  →","View details  →"):q("Paketi başlat  →","Start pack  →"),0x44ffffff,FG,started?()->details(plan.selectedToday()):this::confirmStart);footer.setBackground(edge(0x33ffffff,13,0x80ded7ff));
 }
 void confirmStart(){
    new AlertDialog.Builder(a).setTitle(q("16 günlük yerel QA paketi","16-day local QA pack")).setMessage(q("8 uygulamanın her günkü gerçek test kayıtları tutulur. Bugün ilk gün olarak kaydedilir. Bu plan, Play kapalı test onayı veya katılımı değildir.","Record real daily QA across 8 apps. Today becomes day one. This personal plan is not Play enrollment or approval.")).setNegativeButton(q("Vazgeç","Cancel"),null).setPositiveButton(q("Başlat","Start"),(dlg,n)->{if(plan.begin())details(1);else h.alert(q("Yerel plan kaydedilemedi.","Could not save local plan."));}).show();
 }
 void mosaic(LinearLayout c,String[] pkgs){
   int n=pkgs.length;for(int i=0;i<n;i+=4){LinearLayout r=row();r.setGravity(Gravity.CENTER);LinearLayout.LayoutParams rowLp=lp(-1,46);rowLp.bottomMargin=d(7);c.addView(r,rowLp);for(int k=i;k<Math.min(n,i+4);k++){
      int j=Arrays.asList(AppDirectory.PACKAGES).indexOf(pkgs[k]);FrameLayout f=new FrameLayout(a);LinearLayout.LayoutParams fp=lp(46,46);fp.setMargins(d(5),0,d(5),0);r.addView(f,fp);if(j>=0){LinearLayout temp=row();a.badge(temp,j,46);f.addView(temp,new FrameLayout.LayoutParams(-1,-1));}else{TextView generic=word("QA",14,FG,true);generic.setGravity(Gravity.CENTER);generic.setBackground(color(0xff2a2350,12));f.addView(generic,new FrameLayout.LayoutParams(-1,-1));}
   }}
 }
 void teamCard(JSONObject r){
   LinearLayout c=a.vertical();c.setBackground(grad(0xff4f39bb,0xff302961,18));c.setPadding(d(14),d(14),d(14),d(12));LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=d(12);a.page.addView(c,p);
   label(c,modeLabel(r),11,0xffa4f4ce,true,6);label(c,r.optString("name"),20,FG,true,7);List<String> pkgs=new ArrayList<>();for(JSONObject member:list(r.optJSONObject("users")))pkgs.add(member.optString("pkg"));mosaic(c,pkgs.toArray(new String[0]));
   int n=0,max=0;for(JSONObject member:h.t.targets(r)){n+=h.t.done(r,h.t.me,pid(member));max+=DAYS;} // Teams.DAYS is the real immutable 14 days.
   label(c,pkgs.size()+" "+q("kayıtlı ekip üyesi (14 gün)","recorded team members (14 days)"),12,0xffd7d1f7,false,6);
   if(max>0){meter(c,n,max,0xffc5b1ff,0x55ffffff);label(c,q("Onaylı görev: ","Approved tasks: ")+n+"/"+max,12,0xffd7d1f7,false,7);}
   action(c,q("Ekibi aç  →","Open team  →"),0x44ffffff,FG,()->h.room(r));
 }
 String modeLabel(JSONObject r){return r.has("joining")?q("●  EKİP LİSTESİ ONAYI BEKLENİYOR","●  MEMBER LIST PENDING"):q("●  İMZALI QA EKİBİ","●  SIGNED QA TEAM");}
 void meter(LinearLayout c,int value,int max,int fill,int back){
   FrameLayout f=new FrameLayout(a);f.setBackground(color(back,5));c.addView(f,lp(-1,6));View line=new View(a);line.setBackground(color(fill,5));FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(0,-1);p.gravity=Gravity.START;f.addView(line,p);f.post(()->{p.width=max<=0?0:Math.max(0,Math.min(f.getWidth(),Math.round(f.getWidth()*((float)value/max))));line.setLayoutParams(p);});f.setContentDescription(value+" / "+max);
 }
 void details(int chosen){
    if(plan.start()==null){packs(false);return;}
    a.base("packdetail");a.headerHost.setBackgroundColor(BG);
    LinearLayout back=row();back.setPadding(d(16),d(7),d(16),d(7));a.headerHost.addView(back,lp(-1,55));TextView arrow=word("‹",30,FG,true);arrow.setGravity(Gravity.CENTER);arrow.setBackground(color(0xff30383d,13));back.addView(arrow,lp(43,42));click(arrow,q("Paketlere dön","Back to packs"),()->packs(true));TextView htitle=word(q("Günlük paket","Daily pack"),23,FG,true);htitle.setGravity(Gravity.CENTER_VERTICAL);htitle.setPadding(d(10),0,0,0);back.addView(htitle,new LinearLayout.LayoutParams(0,-1,1));
    a.page.setPadding(d(16),d(8),d(16),d(20));
    boolean[][] done=plan.evidence();LinearLayout days=row();a.page.addView(days,lp(-1,26));int current=plan.today();
    for(int n=1;n<=PackPlan.DAYS;n++){final int day=n;boolean complete=PackPlan.completed(done,n)==AppDirectory.PACKAGES.length;boolean future=plan.date(n).isAfter(LocalDate.now());DayDot dot=new DayDot(day,day==chosen,complete,future);days.addView(dot,new LinearLayout.LayoutParams(0,-1,1));click(dot,q("Gün ","Day ")+day+(complete?" · "+q("Tamamlandı","Complete"):""),()->details(day));}
    gap(a.page,13);
    LinearLayout blue=a.vertical();blue.setBackground(grad(0xff327be8,0xff4fbce1,19));blue.setPadding(d(15),d(16),d(15),d(15));a.page.addView(blue,lp(-1,-2));
    label(blue,q("Gün ","Day ")+chosen+" / 16 (14+2)",21,FG,true,14);boolean today=chosen==current;
    String date=plan.date(chosen).toString();int count=PackPlan.completed(done,chosen),total=AppDirectory.PACKAGES.length;
    label(blue,today?q("Bugünkü ilerleme","Today's progress"):q("Seçilen gün • ","Selected day • ")+date,18,FG,true,6);
    label(blue,count+" / "+total+" "+q("uygulama","apps"),16,0xffe2f7ff,false,10);
    meter(blue,count,total,FG,0x55ffffff);
    label(blue,today?(total-count)+" "+q("uygulama kaldı","apps remaining"):plan.date(chosen).isAfter(LocalDate.now())?q("Bu gün henüz başlamadı.","This day has not started."):q("Geçmiş gün; yeni sonuçlar bugüne işlenir.","Past day; new results are recorded for today."),14,0xffe1f6ff,false,0).setPadding(0,d(9),0,0);
    gap(a.page,14);
    for(int i=0;i<total;i++){
      final int app=i;LinearLayout r=row();r.setPadding(d(3),d(9),d(3),d(9));a.page.addView(r,lp(-1,86));a.badge(r,i,67);LinearLayout w=fill(r);w.setPadding(d(12),0,d(7),0);TextView title=label(w,AppDirectory.NAMES[i],17,FG,true,6);title.setMaxLines(2);boolean checked=done[chosen-1][i];label(w,checked?(today?q("Bugün Test Edildi","Tested today"):q("Test kaydı mevcut","Test record exists")):today?q("Test bekliyor","Test pending"):q("Kayıt yok","No record"),13,checked?GREEN:SUB,true,0);
      if(checked)r.addView(new Glyph(3,GREEN),lp(36,36));else if(today){TextView b=word(q("Test et","Test"),14,FG,true);b.setGravity(Gravity.CENTER);b.setBackground(color(0xff263b57,18));r.addView(b,lp(72,46));click(b,q("Test et · ","Test · ")+AppDirectory.NAMES[i],()->a.testAppFromHome(app));}
      View line=new View(a);line.setBackgroundColor(0xff30383d);LinearLayout.LayoutParams ln=lp(-1,1);ln.leftMargin=d(82);a.page.addView(line,ln);
    }
    gap(a.page,10);label(a.page,q("Tamamlandı işareti yalnız bu cihazdaki o tarihte kaydedilen gerçek QA sonucu veya kişisel gözlemden gelir. Google Play katılımcı kaydı değildir.","Checked marks require a genuine QA result or personal observation recorded on this device for that date. Not Play participation."),12,SUB,false,0);
 }
 final class DayDot extends View{
   final int day;final boolean selected,done,future;final Paint p=new Paint(3);DayDot(int n,boolean s,boolean c,boolean f){super(a);day=n;selected=s;done=c;future=f;}
   @Override protected void onDraw(Canvas c){float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-d(1);p.setColor(selected?0xffef5b56:done?0xff399d72:future?0xff40484c:0xff606b70);c.drawCircle(x,y,r,p);p.setColor(FG);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(Math.min(d(11),getWidth()*.55f));p.setTextAlign(Paint.Align.CENTER);c.drawText(""+day,x,y-(p.ascent()+p.descent())/2,p);}
 }
 final class Bell extends View{
   final int count;Paint p=new Paint(3);Bell(int c){super(a);count=c;}
   @Override protected void onDraw(Canvas c){c.save();c.translate(getWidth()/2f,getHeight()/2f);float scale=d(1);c.scale(scale,scale);p.setColor(FG);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);Path bell=new Path();bell.moveTo(-8,5);bell.lineTo(-6,0);bell.lineTo(-6,-3);bell.cubicTo(-6,-12,6,-12,6,-3);bell.lineTo(6,0);bell.lineTo(8,5);bell.close();c.drawPath(bell,p);c.drawArc(-3,4,3,10,0,180,false,p);if(count>0){p.setStyle(Paint.Style.FILL);p.setColor(0xffec4c4f);c.drawCircle(10,-12,7,p);p.setColor(FG);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(count>9?8:10);c.drawText(count>99?"99+":""+count,10,-12-(p.ascent()+p.descent())/2,p);}c.restore();}
 }
 final class Glyph extends View{
   final int kind,ink;final Paint p=new Paint(3);Glyph(int k,int i){super(a);kind=k;ink=i;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
   @Override protected void onDraw(Canvas c){c.save();float x=getWidth()/2f,y=getHeight()/2f;float s=Math.min(getWidth(),getHeight())/32f;c.translate(x,y);c.scale(s,s);p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
   if(kind==0){c.drawCircle(-3,-3,7,p);c.drawLine(2,2,11,11,p);}else if(kind==1){c.drawLine(-10,0,10,0,p);c.drawLine(0,-10,0,10,p);}else if(kind==2){c.drawLine(-5,-7,2,0,p);c.drawLine(2,0,-5,7,p);}else{p.setStyle(Paint.Style.FILL);c.drawCircle(0,0,12,p);p.setColor(0xff16362b);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.8f);c.drawLine(-6,0,-1,5,p);c.drawLine(-1,5,7,-5,p);}c.restore();}
 }
}
