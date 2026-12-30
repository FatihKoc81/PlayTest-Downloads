package com.fatihkoc.testersqajournal;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import android.text.*;
import android.os.*;
import org.json.*;
import java.util.*;
import java.io.*;
import static com.fatihkoc.testersqajournal.Teams.*;
import static com.fatihkoc.testersqajournal.MainActivity.*;

final class TeamHub {
    static final int OPEN=71, IMAGE=72, SAVE=73;
    static final int INDIGO=0xff4b51bf, NIGHT=0xff142e40, MINT=0xff77f6d1;
    final MainActivity a; final TeamStore files; final TestRun run;
    Teams t; Runnable back;
    String sendData, currentSlot="", photoSlot="";
    EditText note;
    byte[] photo;
    boolean grantPending; JSONObject afterPlay;
    interface Work {void run()throws Exception;}
    interface Load<T>{T load()throws Exception;}
    interface Done<T>{void use(T data)throws Exception;}
    TeamHub(MainActivity ctx){a=ctx;files=new TeamStore(a);run=new TestRun(a);}
    String q(String tr,String en){return a.q(tr,en);}
    String cancel(){return q("Vazgeç","Cancel");}
    String self(){return q("Sen","You");}
    String peer(){return q("Ortak","Partner");}
    String groupName(){return q("Grup","Group");}
    String duo(){return q("Teke tek","One to one");}
    String importLabel(){return q("Davet veya dosya al","Import invitation or file");}
    String error(){return q("Bilgileri kontrol edin. Dosya bu ekibe ait olmalı ve daha önce işlenmemiş olmalı.","Check the details. Files must belong to this team and must be new.");}
    void alert(String msg){if(!a.isFinishing()&&!a.isDestroyed())new AlertDialog.Builder(a).setTitle("Test Pro+").setMessage(msg).setPositiveButton(q("Tamam","OK"),null).show();}
    void toast(String s){Toast.makeText(a,s,Toast.LENGTH_SHORT).show();}
    void guarded(Work fn){try{fn.run();}catch(ActivityNotFoundException e){alert(q("Bu işlem için uygun uygulama bulunamadı.","No app is available for this action."));}catch(Exception e){alert(error());}}
    <T>void async(Load<T> fn,Done<T> done,String err){
        AlertDialog dlg=new AlertDialog.Builder(a).setMessage(q("Hazırlanıyor…","Preparing…")).setCancelable(false).show();
        new Thread(()->{try{T result=fn.load();a.runOnUiThread(()->{if(a.isFinishing()||a.isDestroyed())return;dlg.dismiss();guarded(()->done.use(result));});}
        catch(Exception ex){a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed()){dlg.dismiss();alert(err);}});}},"private-transfer").start();
    }
    void init(Runnable action){
        if(t!=null){t.today=TeamStore.date();action.run();return;}
        async(files::open,x->{t=x;action.run();},q("Cihazdaki özel ekip anahtarına erişilemedi. Telefonun kilidini açıp tekrar deneyin.","Cannot open this device's team key. Unlock the device and try again."));
    }
    void check(String title,String body,String yes,Runnable action){
        new AlertDialog.Builder(a).setTitle(title).setMessage(body).setNegativeButton(cancel(),null).setPositiveButton(yes,(d,w)->action.run()).show();
    }
    LinearLayout box(){return a.card();}
    TextView l(LinearLayout p,String s,int size,int col,boolean bold){return a.text(p,s,size,col,bold);}
    TextView small(LinearLayout c,String s){return l(c,s,13,SUB,false);}
    void btn(LinearLayout p,String s,boolean solid,Runnable f){a.button(p,s,solid,f);}
    Button mini(LinearLayout row,String title,boolean primary,Runnable f){return a.smallButton(row,title,title,primary,f);}
    void head(String title,Runnable prev){
        a.base("hub");back=prev;
        LinearLayout r=a.pair(a.page);
        TextView b=new TextView(a);b.setText("‹");b.setTextSize(29);b.setPadding(0,0,0,a.dp(3));b.setGravity(Gravity.CENTER);b.setTextColor(FG);
        b.setBackground(a.bg(PANEL,15));b.setContentDescription(q("Geri","Back"));b.setOnClickListener(v->prev.run());b.setFocusable(true);
        r.addView(b,new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));
        TextView h=new TextView(a);h.setText(title);h.setTypeface(Typeface.DEFAULT,Typeface.BOLD);h.setTextSize(21);h.setTextColor(FG);h.setPadding(a.dp(12),0,0,0);
        r.addView(h,new LinearLayout.LayoutParams(0,-2,1));r.setPadding(0,0,0,a.dp(8));
    }
    LinearLayout hero(){
        LinearLayout h=box();GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff10173c,0xff262368,0xff5347cb});
        d.setCornerRadius(a.dp(21));h.setBackground(d);h.setPadding(a.dp(17),a.dp(15),a.dp(17),a.dp(14));return h;
    }
    void chip(LinearLayout row,String label,int color,int bg,Runnable fn){
        TextView x=new TextView(a);x.setText(label);x.setTextColor(color);x.setTextSize(12);x.setTypeface(Typeface.DEFAULT,Typeface.BOLD);x.setBackground(a.bg(bg,11));
        x.setPadding(a.dp(10),a.dp(7),a.dp(10),a.dp(7));x.setGravity(Gravity.CENTER);if(fn!=null){x.setOnClickListener(v->fn.run());x.setFocusable(true);}row.addView(x);
    }
    LinearLayout fill(LinearLayout p){LinearLayout c=a.vertical();p.addView(c,new LinearLayout.LayoutParams(0,-2,1));return c;}
    String privacy(){return q("Takma ad, uygulama ve görev ekip listesinde görünür. Davet ve ekip listesi imzalıdır ancak şifreli değildir; ekran görüntüsünü ve gözlemi yalnızca seçtiğin uygulama sahibine şifreli gönderirsin. Test süresi yalnızca açık iznin varsa telefonda hesaplanır. Bildirimde yalnız kategori ve doğrulanmış kimlik/referans senin seçtiğin alıcıyla paylaşılır; görüntü otomatik gönderilmez. Kişisel bilgi paylaşma. Paylaşılan dosyalar karşı cihazda kalabilir.","Your alias, app and task are visible to your team. Invitations and rosters are signed but not encrypted; screenshots and observations are encrypted for the selected app owner. Usage time is calculated locally only after your consent. Abuse reports share category and verified ID/reference with a recipient you choose, never an automatic screenshot. Avoid personal information. Shared files may remain on other devices.");}
    void welcome(Runnable enter){
        LinearLayout c=hero();ImageView logo=new ImageView(a);logo.setImageResource(R.drawable.owner_neon_icon);logo.setContentDescription("Test Pro+");
        c.addView(logo,new LinearLayout.LayoutParams(a.dp(66),a.dp(66)));
        l(c,"Test Pro+",29,PANEL,true);
        l(c,q("Birlikte test edelim.","Voluntary QA teams."),19,MINT,true);
        l(c,q("Teke tek, Nova ile veya grup testlerini 14 gün boyunca takip et.","Track swaps, one-way tests and groups over 14 days."),15,0xffdaf2ee,false);
        LinearLayout x=box();
        step(x,"01",q("Ekip kur veya katıl","Create or join"),q("Davet dosyanı paylaş, ekibini kendin seç.","Share your invitation and choose your team."));
        step(x,"02",q("30 saniye test et","Test for 30 seconds"),q("Ekran görüntüsü ve gözlemini ekle.","Add a screenshot and observation."));
        step(x,"03",q("Rapor onaylanınca 20 Nova kazan","Earn 20 Nova per approved report"),q("100 Nova ile yerel ekip listende 24 saat öne çık.","Feature a team on your device for 24 hours for 100 Nova."));
        btn(a.page,q("18 yaşındayım veya daha büyüğüm · Başla","I’m 18 or older · Start"),true,enter);
        small(a.page,privacy());
        LinearLayout links=a.pair(a.page);mini(links,a.tr?"English":"Türkçe",false,()->{a.applyLanguage(a.tr?"en":"tr");a.admission();});
        mini(links,q("Çıkış","Exit"),false,a::finish);
    }
    void step(LinearLayout p,String n,String title,String desc){
        LinearLayout r=a.pair(p);chip(r,n,ACC,0xffdef5ef,null);LinearLayout w=fill(r);w.setPadding(a.dp(11),a.dp(5),0,0);
        l(w,title,15,FG,true);small(w,desc);
    }
    void home(){
        back=null;
        if(t==null){
            new DarkWorkspace(this).home();
            init(()->{if("home".equals(a.screen)){home();String interrupted=run.finish();if(interrupted!=null)restore(interrupted);}});
            return;
        }
        t.today=TeamStore.date();new DarkWorkspace(this).home();
    }
    void stat(LinearLayout row,int value,String s,int color,Runnable fn){
        a.metric(row,""+value,s,color);View child=row.getChildAt(row.getChildCount()-1);child.setFocusable(true);child.setOnClickListener(v->fn.run());
    }
    String pointsMode(){return q("Nova ile test","For Nova");}
    String mode(JSONObject r){return bounty(r)?pointsMode():solo(r)?duo():groupName();}
    void pointsPage(){
        if(!terms(this::pointsPage))return;
        head(pointsMode(),a::home);
        LinearLayout h=hero();
        l(h,q("KARŞILIKSIZ TEST","ONE-WAY TEST"),12,MINT,true);
        l(h,q("Rapor başına +20 Nova","+20 Nova per approved report"),21,PANEL,true);
        l(h,q("Uygulaman olmadan katıl. Testi yap, ekran görüntünü ve gözlemini gönder. Geliştirici onaylayınca yanıtı içe aktar.","No app needed. Test, send a screenshot and a note, then import the developer’s approval."),14,PANEL,false);
        btn(a.page,q("Test davetini aç","Open an invitation"),true,this::inbox);
        btn(a.page,q("Uygulamama testçi bul","Invite testers for my app"),false,()->form(-1,null,-1));
        a.section(q("Puanlı görevlerim","My one-way tests"),q("Puanlar","Points"),this::wallet);
        int count=0;
        for(JSONObject r:t.sorted())if(bounty(r)){teamCard(r);count++;}
        if(count==0)small(box(),q("Henüz davet yok. Bir geliştiriciden Test Pro+ puanlı test dosyasını iste.","Ask a developer for a Test Pro+ one-way invitation."));
    }
    void publish(JSONObject r){
        async(()->t.promotion(r),s->offer(s,"Vitrin",q("Ekip üyelerine gönder. Dosyayı açtıklarında uygulaman görev listelerinde öne çıkar.","Send this to team members to move your app up in their tasks.")),error());
    }
    void promoteRow(JSONObject r,LinearLayout c){
        if(!t.canPromote(r))return;
        if(featured(r,t.me)){
            l(c,q("★ Öne çıktı · ","★ Featured until ")+android.text.format.DateFormat.format("dd MMM HH:mm",until(r,t.me)),14,ACC,true);
            
        }else{
            btn(c,q("Öne çıkar · 100 Nova","Feature · 100 Nova"),false,()->{
                if(t.balance()<COST){alert((COST-t.balance())+q(" Nova daha gerekiyor. Her onaylı rapor +20 Nova."," more Nova needed. Each approval earns 20."));return;}
                check(q("24 saat öne çıkar","Feature for 24 hours"),q("100 Nova harcanır. Yalnızca bu cihazdaki ekip listende üst sırada görünür. Kalan Nova ","Costs 100 Nova. Only your own device will show this team first. Remaining balance ")+(t.balance()-COST),q("Onayla","Confirm"),()->guarded(()->{t.promote(r);room(r);}));
            });
        }
    }
    void wallet(){
        head(q("Novalarım","My Nova"),a::home);int total=t.score();
        LinearLayout h=hero();l(h,q("EKİP NOVA","TEAM NOVA"),12,MINT,true);l(h,t.balance()+" Nova",30,PANEL,true);
        a.progress(h,Math.min(t.balance(),PACK),PACK,MINT);l(h,q("Kazanılan ","Earned ")+total+q("   ·   Harcanan ","   ·   Spent ")+(total-t.balance()),14,PANEL,true);
        a.section(q("24 saat öne çıkar","Feature for 24 hours"),null,null);
        int count=0;
        for(JSONObject r:t.sorted())if(t.canPromote(r)){
            LinearLayout item=box();l(item,member(r,t.me).optString("app"),17,FG,true);small(item,r.optString("name"));promoteRow(r,item);count++;
        }
        if(count==0)btn(a.page,q("Önce uygulamanı ekle","Add your app first"),true,()->form(-1,null,-1));
        LinearLayout c=box();l(c,q("Her onaylı rapora +20 Nova","Each approved report earns +20 Nova"),17,FG,true);
        small(c,q("Aynı uygulama için günde bir kez. 100 Nova ile yerel ekip listende 24 saat öne çık. Yıldız, kurulum ve mağaza yorumu Nova getirmez.","Once per app per day. Feature a team on your device for 24 hours for 100 Nova. No Nova for stars, installs or reviews."));
        btn(c,q("Onaylı raporlar","Approved reports"),true,()->all(2));a.qaEntry();
    }
    void ownerGroup(){
        head(q("FK Game test grubu","FK Game testing group"),a::home);
        LinearLayout h=hero();l(h,q("8 UYGULAMA","8 APPLICATIONS"),12,MINT,true);l(h,"FK Game",26,PANEL,true);
        l(h,q("Sahibimizin sekiz uygulaması, tek test kataloğunda.","Our eight owner apps in a single test catalog."),14,0xffdaf2ee,false);
        btn(a.page,q("Google test grubunu aç","Open Google testing group"),true,()->a.openExternal(AppDirectory.GROUP_URL));
        small(a.page,q("Bu hazır uygulama grubudur; üye veya tester sayısı göstermez. Google Grubu'na ve her kapalı teste gönüllü olarak ayrı ayrı katılın.","This preconfigured app group is not a count of members or testers. Join the Google Group and each closed test voluntarily and separately."));
        for(int n=0;n<AppDirectory.NAMES.length;n++){
            final int i=n;
            a.appRow(a.page,i,true,()->a.appDetail(i));
            LinearLayout row=a.pair(a.page);
            a.smallButton(row,q("Katıl","Join"),q("Kapalı test · ","Closed test · ")+AppDirectory.NAMES[i],true,()->a.openTestingPage(i));
            a.smallButton(row,q("Aç","Open"),q("Uygulamayı aç · ","Open app · ")+AppDirectory.NAMES[i],false,()->a.launchOrOffer(i));
        }
        small(a.page,q("Test sonucu gerçek gözlem ve hata raporlarıyla kaydedilir. Kurulum, yıldız veya katılım için Nova yoktur.","Record genuine observations and bug reports. No Nova for installation, stars or enrollment."));
    }
    void groups(){
        if(t==null){init(this::groups);return;}
        t.today=TeamStore.date();new DarkWorkspace(this).teams();
    }
    void teamCard(JSONObject r){
        LinearLayout c=box();c.setClickable(true);c.setFocusable(true);c.setOnClickListener(v->room(r));
        LinearLayout row=a.pair(c);LinearLayout w=fill(row);l(w,(featured(r,t.me)?"★ ":"")+r.optString("name"),17,FG,true);
        int n=r.optJSONObject("reqs").length();
        small(w,r.has("joining")?q("Liste onayı bekleniyor","Awaiting member list"):n>0?n+q(" yeni istek"," requests"):mode(r)+"   ·   "+size(r)+" / "+r.optInt("cap")+q(" kişi"," people"));
        chip(row,n>0?""+n+"  ›":q("Aç  ›","Open  ›"),ACC,0xffeeedff,()->room(r));a.progress(c,size(r),r.optInt("cap"),ACC);
    }

    void chooseMode(int idx){
        init(()->new AlertDialog.Builder(a).setTitle(q("Test biçimi","Test type")).setItems(new String[]{duo(),pointsMode(),groupName()},(d,i)->form(i==0?2:i==1?-1:13,null,idx)).show());
    }
    void form(int cap,JSONObject invite,int idx){
        if(!terms(()->form(cap,invite,idx)))return;
        boolean host=invite==null,paid=host?cap==-1:bounty(invite),one=cap==2,guest=paid&&!host;
        int capacity=paid?13:cap;
        head(paid?pointsMode():!host?q("Ekibe katıl","Join a team"):one?q("Teke tek test","One-to-one test"):q("Grup kur","New group"),a::home);
        if(!host){
            LinearLayout inv=box();l(inv,invite.optString("name"),19,FG,true);JSONObject u=invite.optJSONObject("owner");
            small(inv,u.optString("name")+"   ·   "+u.optString("app"));small(inv,u.optString("pkg"));l(inv,u.optString("task"),14,FG,true);peerSafety(inv,invite.optString("from"),u.optString("name"),null,a::home);
        }
        LinearLayout x=box();
        if(paid)small(x,guest?q("Yalnızca testçi olarak katılacaksın. Kendi uygulaman gerekmez.","Join as a tester without submitting an app."):q("12 testçiye kadar davet et. Sadece senin uygulaman test edilir.","Invite up to 12 testers for your app only."));
        EditText title=host&&!one&&!paid?a.input(x,q("Grup adı","Group name"),46,1):null;
        int[] limit={capacity};
        if(title!=null){
            small(x,q("Toplam kişi sayısı, sen dahil","Total members including you"));
            LinearLayout s=a.pair(x);
            int[] vals={4,8,13,16};Button[] bs=new Button[4];
            for(int i=0;i<4;i++){int k=i;bs[i]=mini(s,""+vals[i],cap==vals[i],()->{
                limit[0]=vals[k];for(int j=0;j<4;j++){bs[j].setTextColor(k==j?PANEL:ACC);bs[j].setBackground(a.bg(k==j?ACC:0xffeeedff,11));}
            });}
            small(x,q("13 kişilik grupta her uygulama için 12 ortak olur.","A group of 13 gives each app 12 partners."));
        }
        EditText name=a.input(x,q("Takma adın","Your alias"),26,1);
        name.setText(files.prefs.getString("alias",""));
        LinearLayout project=a.vertical();x.addView(project);if(guest)project.setVisibility(View.GONE);
        EditText app=a.input(project,q("Uygulamanın adı","App name"),52,1);
        EditText pkg=a.input(project,q("Paket adı veya Play bağlantısı","Package name or Play link"),360,1);
        pkg.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        pkg.setHint("com.ornek.uygulama");
        Runnable fillFromList=()->new AlertDialog.Builder(a).setTitle(q("Uygulama seç","Select app")).setItems(AppDirectory.NAMES,(d,n)->{app.setText(AppDirectory.NAMES[n]);pkg.setText(AppDirectory.PACKAGES[n]);}).show();
        if(idx>=0){app.setText(AppDirectory.NAMES[idx]);pkg.setText(AppDirectory.PACKAGES[idx]);}
        btn(project,q("Listemden seç","Choose from my list"),false,fillFromList);
        EditText task=a.input(project,q("Ortağın neyi test etsin?","What should your partner test?"),180,2);
        task.setHint(q("Örn. profil fotoğrafını değiştirip kaydet.","E.g. update and save the profile photo."));
        CheckBox consent=new CheckBox(a);consent.setText(guest?q("Takma adımı ekiple paylaş.","Share my alias with the team."):q("Takma adım, uygulamam ve görevim ekiple paylaşılsın.","Share my alias, app and task with this team."));consent.setTextColor(FG);x.addView(consent);
        btn(a.page,host?q("Oluştur ve davet et","Create and invite"):q("Katılım isteği hazırla","Prepare request"),true,()->{
            if(val(name).length()<2){toast(q("En az 2 karakterlik bir takma ad gir.","Enter at least 2 characters."));return;}
            if(!consent.isChecked()){toast(q("Ekip paylaşımını onayla.","Please confirm team sharing."));return;}
            try{
                t.today=TeamStore.date();
                String alias=val(name),product=val(app);String shortTitle=product.substring(0,Math.min(36,product.length()));
                JSONObject user=guest?t.volunteer(alias):Teams.profile(t.wire.pub,alias,product,val(pkg),val(task),t.today);
                JSONObject r=host?t.create(paid?shortTitle+q(" · Nova"," · Nova"):one?shortTitle+q(" · İkili"," · Duo"):val(title),limit[0],user,paid):t.join(invite,user);
                files.prefs.edit().putString("alias",alias).apply();
                room(r);if(host)invite(r,false);else request(r);
            }catch(Exception e){alert(q("Adlar en az 2, görev en az 8 karakter olmalı. Paket adını veya Play bağlantısını kontrol et. Her ortak farklı bir uygulama eklemeli.","Names require 2 characters and the task requires 8. Check the package or Play link. Each member must add a different app."));}
        });
        small(a.page,q("Test planı 14 gün. Zaman dilimi Türkiye. Google Play katılımını her üye kendisi yönetir.","A 14-day schedule in Türkiye time. Each member manages their own Google Play participation."));
    }
    String val(EditText e){return e.getText().toString().trim().replaceAll("\\s+"," ");}
    void invite(JSONObject r,boolean roster){
        async(()->t.share(r,roster),s->offer(s,roster?"Ekip":"Davet",!roster&&bounty(r)?q("Daveti testçilere gönder. Takma adlarıyla katılabilirler.","Share with testers. Only an alias is needed."):roster?q("Güncel listeyi onayladığın tüm üyelere gönder. Üyeler aynı dosyayı içe aktarınca görevler açılır.","Send the current roster to every accepted member. Importing it unlocks tasks."):q("Daveti yalnızca seçtiğin kişilere gönder. Karşı taraf kendi uygulamasını ekleyip katılım isteğini geri yollar.","Send to your chosen partners. Each adds an app and returns a request.")),error());
    }
    void request(JSONObject r){async(()->t.request(r),s->offer(s,"Katilim",q("Bu dosyayı davet sahibine gönder. Onaydan sonra gelecek ekip listesini içe aktar.","Send this to the host, then import their approved roster.")),error());}
    void room(JSONObject r){
        if(t.roomBlocked(r)){groups();return;}t.today=TeamStore.date();head(r.optString("name"),this::groups);
        boolean host=own(r,t.me);JSONObject mine=member(r,t.me);
        LinearLayout h=hero();l(h,mode(r)+"    /    "+size(r)+" • "+r.optInt("cap")+q(" kişi"," people"),13,MINT,true);
        JSONObject u=bounty(r)?member(r,r.optString("owner")):mine==null?r.optJSONObject("joining"):mine;
        l(h,u.optString("app"),23,PANEL,true);l(h,u.optString("task"),14,0xffd6f5ed,false);
        promoteRow(r,a.page);
        if(mine==null){small(a.page,q("Kurucu isteğini kabul ettikten sonra ekip listesini buradan al.","After the host accepts you, import the roster here."));btn(a.page,q("Katılım isteğini paylaş","Share join request"),true,()->request(r));}
        if(host){
            for(JSONObject req:list(r.optJSONObject("reqs"))){
                if(t.blocked(pid(req)))continue;
                LinearLayout c=box();l(c,q("Katılım isteği","Join request")+"  ·  "+req.optString("name"),15,ACC,true);
                if(!bounty(r)){l(c,req.optString("app"),19,FG,true);small(c,req.optString("pkg"));small(c,req.optString("task"));}
                LinearLayout actions=a.pair(c);
                mini(actions,q("Kabul et","Accept"),true,()->guarded(()->{t.accept(r,pid(req),true);room(r);invite(r,true);}));
                mini(actions,q("Reddet","Decline"),false,()->guarded(()->{t.accept(r,pid(req),false);room(r);}));peerSafety(c,pid(req),req.optString("name"),null,()->room(r));
            }
            LinearLayout row=a.pair(a.page);
            if(size(r)<r.optInt("cap"))mini(row,q("Davet et","Invite"),true,()->invite(r,false));
            if(size(r)>1)mini(row,q("Listeyi paylaş","Share roster"),false,()->invite(r,true));
            if(size(r)==1)small(a.page,q("Davetini gönder. Gelen isteği dosya olarak alıp kabul et, ardından ekip listesini paylaş.","Send your invitation. Import the reply, accept it, then share the roster."));
        }
        btn(a.page,importLabel(),false,this::inbox);
        if(bounty(r)&&host){
            a.section(q("Testçiler","Testers"),q("İncele","Review"),()->all(1));
            for(JSONObject m:list(r.optJSONObject("users")))if(!pid(m).equals(t.me)){
                LinearLayout card=box();int done=t.done(r,pid(m),t.me);
                l(card,m.optString("name")+"  ·  "+done+"/14",16,FG,true);
                a.progress(card,done,14,ACC);
                JSONObject report=t.get(r,pid(m),t.me,t.day(r,pid(m)));
                if(report!=null&&!t.hidden(report))btn(card,state(report),false,()->details(report,()->room(r)));peerSafety(card,pid(m),m.optString("name"),null,()->room(r));
            }
        }else if(mine!=null&&size(r)>1){
            int total=0,n=0;for(JSONObject m:list(r.optJSONObject("users")))if(!pid(m).equals(t.me)){
                n++;String id=pid(m);if("ok".equals(status(t.get(r,t.me,id,t.day(r,id)))))total++;
            }
            a.section(q("Bugünün paketi","Today's pack"),total+" / "+n,()->all(0));a.progress(a.page,total,n,ACC);
            for(JSONObject m:t.targets(r))taskCard(r,m);
        }
        btn(a.page,q("Ekip geçmişi","Team history"),false,()->history(r));
        btn(a.page,q("Bu ekipteki yerel verilerimi sil","Delete local team data"),false,()->check(q("Ekip verileri silinsin mi?","Delete team data?"),q("Bu telefondaki ekip ve kanıtlar silinir. Paylaşılan kopyalar diğer kişilerde kalabilir. Kazandığın Nova korunur.","Erases local team details and proofs. Other people may retain shared copies. Earned Nova remain."),q("Sil","Delete"),()->guarded(()->{
            t.remove(r);files.purge(t);photo=null;photoSlot="";sendData=null;SharedPreferences.Editor ed=run.prefs.edit();for(String k:run.prefs.getAll().keySet())if(k.startsWith(rid(r)+"."))ed.remove(k);ed.apply();groups();
        })));
    }
    String state(JSONObject p){
        switch(status(p)){
            case "ok":return q("Onaylandı","Approved");
            case "wait":return q("İncelemede","Pending");
            case "redo":return q("Tekrar gönder","Resubmit");
            default:return q("Kanıt yok","No proof");
        }
    }
    void taskCard(JSONObject r,JSONObject u){
        String who=pid(u);int d=t.day(r,who);JSONObject out=t.get(r,t.me,who,d),in=t.get(r,who,t.me,d);
        LinearLayout c=box();LinearLayout row=a.pair(c);LinearLayout w=fill(row);l(w,u.optString("app"),18,FG,true);small(w,u.optString("name"));
        chip(row,d>14?q("Süre bitti","Ended"):Math.max(d,0)+" / 14",ACC,0xffe2f5ed,null);
        LinearLayout s=a.pair(c);LinearLayout left=fill(s),right=fill(s);
        l(left,self()+"  ·  "+t.done(r,t.me,who)+"/14",12,BLUE,true);l(right,peer()+"  ·  "+t.done(r,who,t.me)+"/14",12,INDIGO,true);
        a.progress(left,t.done(r,t.me,who),14,BLUE);a.progress(right,t.done(r,who,t.me),14,INDIGO);
        small(left,state(out));small(right,state(in));if(bounty(r)){right.setVisibility(View.GONE);l(c,q("Onaylanınca +20 Nova","+20 Nova on approval"),13,ACC,true);}
        peerSafety(c,who,u.optString("name"),null,()->room(r));
        if(d>=1&&d<=14){
            if(out==null||"redo".equals(status(out)))btn(c,out==null?q("Testi başlat","Start test"):q("Kanıtı düzelt","Fix proof"),true,()->task(r,who));
            else btn(c,q("Raporum","My report"),false,()->details(out,()->room(r)));
            if(in!=null&&!t.hidden(in))btn(c,"wait".equals(status(in))?q("Kanıtı incele","Review proof"):q("Ortağın raporu","Partner report"),false,()->details(in,()->room(r)));
        }
    }
    void all(int mode){
        head(new String[]{q("Günlük görevler","Daily tasks"),q("İnceleme bekleyenler","To review"),q("Onaylananlar","Approved"),q("Rapor geçmişi","Report history")}[mode],a::home);
        int n=0;
        if(mode==0){
            for(boolean pinned:new boolean[]{true,false})
            for(JSONObject r:t.sorted())if(active(r,t.me))for(JSONObject u:t.targets(r)){
                if(pinned)continue;
                String uid=pid(u);if(!uid.equals(t.me)&&t.day(r,uid)>0&&t.day(r,uid)<=14){taskCard(r,u);n++;}
            }
        }else{
            List<JSONObject> reports=list(t.items);Collections.reverse(reports);
            for(JSONObject p:reports){
                if(t.hidden(p))continue;
                if(mode==1&&(!"wait".equals(status(p))||!t.me.equals(p.optString("b"))))continue;
                if(mode==2&&(!"ok".equals(status(p))||!t.me.equals(p.optString("a"))))continue;
                reportCard(p,()->all(mode));n++;
            }
        }
        if(n==0){small(box(),q("Bu listede henüz kayıt yok.","No records here yet."));btn(a.page,importLabel(),true,this::inbox);btn(a.page,q("Ekiplerim","My teams"),false,this::groups);}
    }
    void history(JSONObject r){
        head(q("Ekip geçmişi","Team history"),()->room(r));
        int n=0;List<JSONObject> entries=list(t.items);Collections.reverse(entries);
        for(JSONObject p:entries)if(rid(p).equals(rid(r))){reportCard(p,()->history(r));n++;}
        if(n==0)small(box(),q("İlk rapordan sonra burada görünecek.","Reports will appear here."));
    }
    void reportCard(JSONObject p,Runnable prev){
        if(t.hidden(p))return;
        JSONObject r=t.rooms.optJSONObject(rid(p));String from=p.optString("a"),to=p.optString("b");
        String title=member(r,to).optString("app")+"  ·  "+p.optInt("day")+q(". gün"," day");
        a.link(box(),title,(t.me.equals(from)?self():member(r,from).optString("name"))+"   ·   "+state(p),title,()->details(p,prev));
    }

    void resume(){
        if(t==null)return;
        if(afterPlay!=null){JSONObject p=afterPlay;afterPlay=null;sendProof(p);return;}
        int last=t.today;t.today=TeamStore.date();String saved=run.finish();
        if(saved!=null||grantPending||last!=t.today){
            grantPending=false;String s=saved==null?currentSlot:saved;
            if(!restore(s)&&last!=t.today)home();
        }
    }
    boolean restore(String slot){
        if(slot==null)return false;
        String[] k=slot.split("\\.");if(k.length!=4)return false;
        JSONObject r=t.rooms.optJSONObject(k[0]);
        if(r==null||!t.me.equals(k[1])||!active(r,k[2])||!active(r,k[1]))return false;
        if(!assigned(r,t.me,k[2]))return false;
        if(!k[3].equals(""+t.day(r,k[2]))){room(r);return true;}
        task(r,k[2]);return true;
    }
    String termsText(){return q("Bu alan yalnızca gerçek yazılım kalite testine yöneliktir. Taciz, nefret, tehdit, cinsel veya çocuk istismarı içeriği, şiddet, dolandırıcılık, spam, kişisel bilgi ve izinsiz görüntü paylaşımı yasaktır. Yalnızca tanıdığın ve rıza gösteren kişilerle çalış. Hassas bilgileri ve kişileri ekran görüntüsünden kaldır. Nova, kurulum, yorum, yıldız ya da Google Play onayı için verilmez. İçerik cihazda kalır veya seçtiğin kişiye dosyayla paylaşılır. Merkezi ağ veya sunucu moderasyonu yoktur. Engelle, gizle ve bildirim paylaş araçlarını kullanabilirsin.","Only genuine software QA is allowed. Harassment, hate, threats, sexual or child abuse content, violence, fraud, spam, personal data and unauthorized images are prohibited. Work only with consenting trusted people. Remove sensitive content from screenshots. No Nova for installs, ratings, reviews or Play approval. Content stays local or is shared with recipients you choose. No central network or server moderation. Use block, hide and report tools.");}
    boolean terms(Runnable enter){
        if(files.prefs.getBoolean("qaTermsV1",false))return true;
        check(q("QA ekip kuralları","QA team rules"),termsText(),q("Kabul et","Accept"),()->{files.prefs.edit().putBoolean("qaTermsV1",true).commit();enter.run();});return false;
    }
    void peerSafety(LinearLayout c,String id,String name,JSONObject p,Runnable backTo){
        if(id==null||id.equals(t.me))return;
        btn(c,q("Engelle / kötüye kullanımı bildir","Block / report abuse"),false,()->{
            String[] options=p==null?new String[]{q("Kişiyi engelle","Block peer"),q("Kötüye kullanımı bildir","Report abuse")}:
            new String[]{q("Kişiyi engelle","Block peer"),q("Kanıtı yerelde gizle","Hide this evidence locally"),q("Kötüye kullanımı bildir","Report abuse")};
            new AlertDialog.Builder(a).setTitle(q("Güvenlik","Safety")+" · "+name).setItems(options,(dlg,n)->{
                if(n==0)check(q("Bu kişiyi engelle?","Block this peer?"),q("Bu kişiden gelen dosyalar reddedilir ve bulunduğu ekipler cihazında gizlenir. Kayıtlar silinmez.","Future files from this peer are rejected; their rooms are hidden locally. Records are retained."),q("Engelle","Block"),()->guarded(()->{t.blockPeer(id);groups();}));
                else if(p!=null&&n==1)check(q("Bu kanıtı gizle?","Hide this evidence?"),q("Rapor bu cihazda artık gösterilmez.","This evidence is no longer displayed on this device."),q("Gizle","Hide"),()->guarded(()->{t.hideReport(p);backTo.run();}));
                else reportAbuse(id,p);
            }).setNegativeButton(cancel(),null).show();
        });
    }
    void reportAbuse(String id,JSONObject p){
        String[] reasons={q("Taciz veya tehdit","Harassment or threats"),q("Hassas / izinsiz içerik","Sensitive or unauthorized content"),q("Sahtecilik veya spam","Fraud or spam"),q("Diğer yasak içerik","Other prohibited content")};
        new AlertDialog.Builder(a).setTitle(q("Kötüye kullanım nedeni","Reason for abuse report")).setItems(reasons,(dlg,n)->{
            String body=q("QA güvenlik bildirimi","QA safety report")+"\n"+q("Kategori: ","Category: ")+reasons[n]+"\n"+q("Doğrulanmış cihaz kimliği: ","Verified peer ID: ")+id+(p==null?"":"\n"+q("Rapor referansı: ","Report reference: ")+p.optString("ref"));
            files.prefs.edit().putString("abuse."+Wire.uid(),body).apply();
            check(q("Yerel bildirim kaydedildi","Local report recorded"),q("Bu çevrimdışı uygulamada merkezi moderatör yoktur. İstersen bildirimi seçtiğin ekip sorumlusuna veya Google Play kaydındaki Geliştirici iletişimi bölümünde yer alan desteğe paylaş; ekran görüntüsü otomatik eklenmez.","This offline app has no central moderator. You may share the report with a trusted team organizer or the developer contact listed on Google Play. No screenshot is automatically included."),q("Paylaş","Share"),()->{Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,body);a.startActivity(Intent.createChooser(i,q("Bildirimi paylaş","Share report")));});
        }).setNegativeButton(cancel(),null).show();
    }
    void safety(){
        init(()->{head(q("Güvenlik ve kurallar","Safety and rules"),a::settings);small(a.page,termsText());btn(a.page,q("Resmi geliştirici iletişimi (Google Play)","Official developer contact (Google Play)"),false,()->a.openStorePage(7));
            for(Iterator<String> it=t.blocks.keys();it.hasNext();){String id=it.next();LinearLayout c=box();small(c,id);btn(c,q("Engeli kaldır","Unblock"),false,()->check(q("Engeli kaldır?","Unblock?"),q("Bu kişiden dosya yeniden alınabilir.","Files from this peer can be imported again."),q("Kaldır","Unblock"),()->guarded(()->{t.unblockPeer(id);safety();})));}
            for(Map.Entry<String,?> e:files.prefs.getAll().entrySet())if(e.getKey().startsWith("abuse.")){LinearLayout c=box();l(c,q("Kaydedilen bildirim","Saved report"),15,ACC,true);small(c,String.valueOf(e.getValue()));}
        });
    }
    void option(LinearLayout c){small(c,q("Nova yalnızca gerçek ve somut QA raporu içindir. Mağaza puanlama, kurulum veya katılım karşılığı Nova verilmez.","Credit is only for substantive actual QA reports, not store ratings, installs or enrollment."));}
    void preferences(){currentSlot="";
        LinearLayout c=box();l(c,q("Ekip testleri","Team testing"),17,FG,true);option(c);btn(c,q("Kullanım erişimi","Usage access"),false,this::grant);
        btn(c,q("Puanlar ve paketler","Points and packs"),false,()->init(this::wallet));btn(c,q("Güvenlik ve kurallar","Safety and rules"),false,this::safety);
    }
    void grant(){
        check(q("30 saniyelik ölçüm","30-second check"),
            q("Android’in kullanım erişimi, uygulama geçişlerini okumaya izin verir. Yalnızca başlattığın test sırasında hedef uygulamanın ön planda kaldığı süreyi hesaplarız. Kullanım geçmişini kaydetmeyiz veya göndermeyiz. Ayarlarda Test Pro+ için erişimi açıp geri dön.","Usage access lets Android share app transitions. Test Pro+ calculates time in your target app only during a test you start. It never stores or sends your usage history. Allow Test Pro+ in Settings, then return."),q("Ayarlara git","Open settings"),()->guarded(()->{grantPending="hub".equals(a.screen);run.grant();}));
    }
    void task(JSONObject r,String who){
        t.today=TeamStore.date();int d=t.day(r,who);
        if(d<1||d>DAYS){room(r);return;}
        JSONObject target=member(r,who),prev=t.get(r,t.me,who,d);
        if(prev!=null&&!"redo".equals(status(prev))){details(prev,()->room(r));return;}
        head(target.optString("app"),()->room(r));
        String key=slot(r,t.me,who,d);currentSlot=key;
        String pkg=target.optString("pkg");
        int seconds=run.seconds(key);
        LinearLayout h=hero();l(h,d+q(". GÜN  /  14"," / 14 DAYS")+"    ·    "+target.optString("name"),12,MINT,true);
        l(h,target.optString("task"),18,PANEL,true);
        l(h,seconds+" / 30 "+q("saniye","seconds"),22,PANEL,true);a.progress(h,seconds,30,MINT);
        l(h,pkg,12,0xffc7eee9,false);
        if(prev!=null){LinearLayout c=box();l(c,q("Düzeltme istendi","Changes requested"),16,WARN,true);small(c,prev.optString("comment"));}
        if(seconds<30){
            LinearLayout c=box();
            l(c,q("1   Uygulamayı dene","1   Try the app"),17,FG,true);
            small(c,q("Bu düğmeden aç. Görevi dene, ekran görüntüsünü al ve 15 dakika içinde geri dön. Kalan süreyi buradan tamamlayabilirsin.","Open it here, try the task, take a screenshot and return within 15 minutes. You can resume any remaining seconds."));
            LinearLayout options=a.pair(c);
            mini(options,q("Teste katıl","Join test"),false,()->guarded(()->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/apps/testing/"+pkg)))));
            mini(options,"Google Play",false,()->guarded(()->run.play(pkg)));
            if(!run.allowed())btn(c,q("Süre ölçümüne izin ver","Allow time tracking"),true,this::grant);
            else btn(c,seconds>0?(30-seconds)+q(" sn daha dene"," sec left · Continue"):q("Uygulamayı aç ve süreyi başlat","Open app and start timer"),true,()->{
                try{run.start(key,pkg);}catch(ActivityNotFoundException ex){check(q("Uygulama bulunamadı","App not found"),q("Önce test erişimini ve kurulumu kontrol et.","Check test access and installation first."),q("Play’i aç","Open Play"),()->guarded(()->run.play(pkg)));}catch(Exception ex){alert(error());}
            });
        }
        LinearLayout c=box();l(c,q("2   Ekran görüntüsü","2   Screenshot"),17,FG,true);
        small(c,q("Kişisel bilgileri gizle. Play Store yerine test ettiğin özelliği göster.","Hide personal information. Show the feature under test, not a store page."));
        if(photo!=null&&key.equals(photoSlot))guarded(()->previewImage(c,photo));
        btn(c,key.equals(photoSlot)&&photo!=null?q("Görseli değiştir","Replace image"):q("Ekran görüntüsü seç","Select screenshot"),false,()->guarded(()->{
            run.prefs.edit().putString("photoTarget",key).commit();pick(IMAGE,"image/*");
        }));
        note=a.input(c,q("Ne denedin, ne oldu?","What did you try and what happened?"),480,3);
        note.setHint(q("Örn. simgeye dokundum, form açıldı ama kaydetme başarısız oldu.","E.g. I tapped the icon, the form opened but saving failed."));
        String draft=key+".note";
        note.setText(run.prefs.getString(draft,prev==null?"":prev.optString("text")));
        note.addTextChangedListener(new TextWatcher(){public void onTextChanged(CharSequence s,int b,int old,int n){run.prefs.edit().putString(draft,s.toString()).apply();}public void beforeTextChanged(CharSequence s,int b,int old,int n){}public void afterTextChanged(Editable s){}});
        option(c);
        CheckBox consent=new CheckBox(a);consent.setText(q("Görevi gerçekten denedim; seçtiğim görsel ve gözlemimi yalnızca görev sahibine paylaşmayı kabul ediyorum.","I actually tested the task and consent to share the chosen image and observation only with the task owner."));a.page.addView(consent);
        btn(a.page,q("Raporu hazırla","Prepare report"),true,()->{
            if(!consent.isChecked()){alert(q("Gerçek test ve görsel paylaşım onayı gerekli.","Confirm actual QA and image sharing first."));return;}
            if(run.seconds(key)<30){alert(q("Önce uygulamada toplam 30 saniyeyi tamamla.","Complete 30 seconds in the target app first."));return;}
            if(!key.equals(photoSlot)||photo==null||val(note).length()<15){alert(q("Ekran görüntüsü ve en az 15 karakterlik gözlem gerekli.","Add a screenshot and at least 15 characters about the result."));return;}
            t.today=TeamStore.date();if(t.day(r,who)!=d){room(r);return;}
            try{
                JSONObject p=t.report(r,who,run.seconds(key),val(note),photo);
                photo=null;photoSlot="";currentSlot="";run.prefs.edit().remove(draft).remove(key).apply();files.purge(t);
                details(p,()->room(r));
                sendProof(p);
            }catch(Exception e){alert(q("Rapor kaydedilemedi. Bu görev için yeni bir ekran görüntüsü seç.","Could not save. Choose a fresh screenshot for this task."));}
        });
        small(a.page,q("Onay için hazırladığın dosyayı uygulama sahibine gönder.","Send the prepared file to the app owner for approval."));
    }
    void previewImage(LinearLayout c,byte[] data)throws Exception{
        Bitmap bmp=TeamStore.show(data);ImageView view=new ImageView(a);view.setScaleType(ImageView.ScaleType.FIT_CENTER);view.setImageBitmap(bmp);
        view.setBackground(a.bg(0xffe8eff3,12));view.setContentDescription(q("Görüntüyü büyüt","Enlarge screenshot"));view.setFocusable(true);
        c.addView(view,new LinearLayout.LayoutParams(-1,a.dp(215)));
        view.setOnClickListener(v->{ImageView full=new ImageView(a);full.setImageBitmap(bmp);full.setAdjustViewBounds(true);
            AlertDialog dlg=new AlertDialog.Builder(a).setView(full).setPositiveButton(q("Kapat","Close"),null).show();full.setOnClickListener(w->dlg.dismiss());});
    }
    void details(JSONObject p,Runnable prev){
        if(t.hidden(p)){prev.run();return;}
        JSONObject r=t.rooms.optJSONObject(rid(p)),target=member(r,p.optString("b")),source=member(r,p.optString("a"));
        boolean outgoing=t.me.equals(pid(source)),pending="wait".equals(status(p));
        head(outgoing?q("Raporum","My report"):q("Kanıt inceleme","Review evidence"),prev);
        LinearLayout c=box();
        l(c,target.optString("app")+"   ·   "+state(p),18,FG,true);
        small(c,source.optString("name")+"   ·   "+p.optInt("day")+q(". gün"," / 14")+"   ·   "+p.optInt("seconds")+q(" sn"," sec"));
        l(c,target.optString("task"),14,ACC,true);
        l(c,p.optString("text"),16,FG,false);if(!outgoing)peerSafety(c,p.optString("a"),source.optString("name"),p,prev);else peerSafety(c,p.optString("b"),target.optString("name"),null,prev);
        if(p.optInt("credit")>0)l(c,"+"+p.optInt("credit")+" Nova",17,ACC,true);
        if(!p.optString("comment").isEmpty())l(c,p.optString("comment"),15,WARN,true);
        if(outgoing&&pending){btn(c,q("Kanıt dosyasını gönder","Send proof file"),true,()->sendProof(p));small(c,q("Onay, ortağının yanıt dosyasını içe aldığında işlenir.","Import your partner’s reply file to register their decision."));}
        boolean ready=true;try{previewImage(c,files.load(p.optString("image")));}catch(Exception err){ready=false;small(c,q("Görüntü okunamadı.","Image unreadable."));}
        if(outgoing){
            if("redo".equals(status(p))&&t.day(r,pid(target))==p.optInt("day"))btn(a.page,q("Kanıtı düzelt","Fix proof"),true,()->task(r,pid(target)));
            
            small(a.page,q("Yalnızca gerçek QA geribildirimi.", "Genuine QA feedback only."));btn(a.page,importLabel(),false,this::inbox);
        }else if(pending){
            small(a.page,q("Görüntüyü ve gözlemi görevle karşılaştır. Süre, ortağının telefonundan bildirildi.","Compare the image and observations against the task. The time comes from the partner’s phone."));
            if(ready)btn(a.page,q("Raporu onayla","Approve report"),true,()->check(q("Onay verilsin mi?","Approve?"),q("Senaryo, gözlenen sonuç ve ekran görüntüsü gerçekten eşleşiyor mu? Sadece somut kalite raporunu onaylayın.","Does the scenario, observed result and screenshot match? Approve only substantive QA feedback."),q("Onayla","Approve"),()->guarded(()->{t.review(p,true,"");details(p,prev);sendProof(p);})));
            EditText feedback=a.input(a.page,q("Düzeltme gerekiyorsa sebebi","Reason if changes are needed"),180,2);
            btn(a.page,q("Düzeltme iste","Request changes"),false,()->{
                if(val(feedback).length()<4){toast(q("Kısa bir gerekçe gir.","Give a brief reason."));return;}
                guarded(()->{t.review(p,false,val(feedback));details(p,prev);sendProof(p);});
            });
        }else btn(a.page,q("Yanıtı tekrar paylaş","Resend verdict"),true,()->sendProof(p));
    }
    void sendProof(JSONObject p){
        boolean proof=t.me.equals(p.optString("a"));
        async(()->t.send(p),s->offer(s,proof?"Kanit":"Yanit",proof?q("Rapor yalnızca uygulama sahibinin cihazında açılır. Dosyayı ona gönder, yanıtını içe aktar.","Only the app owner’s device can read this report. Send it to them and import their reply."):q("Yanıtı test eden kişiye gönder. Onaylı raporun Nova ödülü yanıt içe aktarılınca işlenir.","Send your decision to the tester. Credit is recorded when they import an approval.")),error());
    }

    void offer(String s,String kind,String msg){
        if(!terms(()->offer(s,kind,msg)))return;
        sendData=s;
        LinearLayout c=a.vertical();c.setPadding(a.dp(19),a.dp(9),a.dp(19),a.dp(5));small(c,msg);
        AlertDialog dia=new AlertDialog.Builder(a).setTitle(q("Dosya hazır","File ready")).setView(c).setNegativeButton(q("Kapat","Close"),null).create();
        btn(c,q("Dosyayı paylaş","Share file"),true,()->guarded(()->{
            Uri u=PacketProvider.make(a,s,kind);
            Intent i=new Intent(Intent.ACTION_SEND).setType("application/octet-stream").putExtra(Intent.EXTRA_STREAM,u)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);i.setClipData(ClipData.newRawUri("Test Pro+",u));
            a.startActivity(Intent.createChooser(i,q("Ekip arkadaşına gönder","Send to teammate")));dia.dismiss();
        }));
        btn(c,q("Telefona kaydet","Save on phone"),false,()->guarded(()->{
            a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream")
                .putExtra(Intent.EXTRA_TITLE,"TestPro-"+kind+"-"+Wire.uid().substring(0,6)+".tpro"),SAVE);dia.dismiss();
        }));
        if(s.length()<24000)btn(c,q("Kodu kopyala","Copy code"),false,()->{
            ((android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Test Pro+",s));toast(q("Kod kopyalandı","Copied"));dia.dismiss();
        });
        dia.show();
    }
    void pick(int code,String type){a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type),code);}
    void inbox(){
        if(!terms(this::inbox))return;
        head(importLabel(),a::home);
        LinearLayout c=box();l(c,q("Ekip dosyası","Team file"),17,FG,true);
        small(c,q("Karşı taraftan gelen .tpro dosyasını seç. Davet, katılım isteği, ekip listesi, kanıt ve yanıt burada açılır.","Choose a .tpro file from a teammate. This accepts invitations, requests, rosters, evidence and replies."));
        btn(c,q("Dosya seç","Choose file"),true,()->guarded(()->pick(OPEN,"*/*")));
        LinearLayout b=box();EditText code=a.input(b,q("Veya ekip kodunu yapıştır","Or paste the team code"),25000,4);
        code.setMaxLines(5);code.setHint("TPRO2.…");
        btn(b,q("Kodu aç","Open code"),false,()->decode(()->code.getText().toString().trim()));
        small(a.page,q("Tanımadığın kişilerle kod paylaşma. Dosyalar kendiliğinden gönderilmez.","Share codes only with trusted people. Nothing is sent automatically."));
    }
    void external(Intent intent){
        if(intent==null||!Intent.ACTION_SEND.equals(intent.getAction()))return;
        try{
            Uri u=intent.getParcelableExtra(Intent.EXTRA_STREAM);a.setIntent(new Intent(Intent.ACTION_MAIN));
            if(u==null||!"content".equals(u.getScheme())||a.getPackageName().concat(".transfer").equals(u.getAuthority()))return;
            check(q("Ekip dosyasını aç","Open team file"),q("Yalnızca tanıdığın birinden gelen dosyayı aç.","Only open files from people you trust."),q("Aç","Open"),()->init(()->decode(()->Wire.utf(files.openFile(u,Wire.MAX)))));
        }catch(Exception ignored){}
    }
    void decode(Load<String> source){
        if(!terms(()->decode(source)))return;
        async(()->t.wire.read(source.load()),v->{
            t.today=TeamStore.date();String kind=v.optString("kind");if(t.blocked(v.optString("from"))){alert(q("Engellenen kişiden dosya reddedildi.","File from blocked peer rejected."));return;}
            if("invite".equals(kind)||"oneway".equals(kind)){
                JSONObject r=t.preview(v);form(r.optInt("cap"),v,-1);return;
            }
            int before=t.score();JSONObject r=t.receive(v);
            room(r);
            if("proof".equals(kind)){JSONObject p=t.get(r,v.optString("from"),t.me,v.optInt("day"));details(p,()->room(r));return;}
            if("verdict".equals(kind)){
                JSONObject p=t.get(r,t.me,v.optString("from"),v.optInt("day"));details(p,()->room(r));
                if(t.score()>before)toast(t.balance()==100?q("+20 Nova · Öne çıkarma hazır!","+20 Nova · Ready to feature!"):q("+20 Nova","+20 Nova"));return;
            }
            toast("join".equals(kind)?q("Yeni katılım isteği","New request"):q("Ekip güncellendi","Team updated"));
        },q("Dosya okunamadı. Doğru kişiye gönderilmiş orijinal Test Pro+ dosyasını seç.","Cannot open this file. Select the original Test Pro+ file for this recipient."));
    }
    boolean result(int code,int status,Intent data){
        if(code!=OPEN&&code!=SAVE&&code!=IMAGE)return false;
        if(status!=Activity.RESULT_OK||data==null||data.getData()==null)return true;
        Uri uri=data.getData();
        if(code==SAVE){
            if(sendData==null){alert(q("Paylaşımı yeniden başlat.","Please start the transfer again."));return true;}
            String packet=sendData;
            async(()->{try(OutputStream out=a.getContentResolver().openOutputStream(uri,"wt")){out.write(Wire.bytes(packet));}return true;},
                ok->toast(q("Kaydedildi","Saved")),q("Dosya kaydedilemedi.","Could not save the file."));return true;
        }
        if(code==OPEN){init(()->decode(()->Wire.utf(files.openFile(uri,Wire.MAX))));return true;}
        String s=run.prefs.getString("photoTarget","");
        init(()->async(()->files.prepare(uri),bytes->{photo=bytes;photoSlot=s;restore(s);},q("Görüntü açılamadı. 18 MB altındaki bir ekran görüntüsünü seç.","Choose a screenshot under 18 MB.")));
        return true;
    }
}
