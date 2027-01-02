package com.fatihkoc.playpanel.owner;

import android.app.Activity;
import android.os.CancellationSignal;
import android.os.SystemClock;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.CustomCredential;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;

/** Production owner uses exact Google UID and legitimate App Check; owner-only reads and stale-only cleanup. */
public final class ProductionOwnerAdapter {
    public interface AuthCallback {void result(boolean signedIn,boolean bindingPending,String safeMessage);}
    public interface ResultCallback {void result(Map<String,Counts> counts,boolean verified,String safeMessage);}
    public static final class Counts {
       public final Long current,today,total,last,opensNow,opensToday,opens7;public final long sourceTime; public final String label="Play · izinli ölçüm";
       Counts(Long current,Long today,Long total,Long last,long sourceTime){this(current,today,total,last,null,null,null,sourceTime);}
       Counts(Long current,Long today,Long total,Long last,Long opensNow,Long opensToday,Long opens7,long sourceTime){this.current=current;this.today=today;this.total=total;this.last=last;this.opensNow=opensNow;this.opensToday=opensToday;this.opens7=opens7;this.sourceTime=sourceTime;}
    }
    private final Activity activity;
    private final String ownerEmail;
    private final ProductionOwnerConfig cfg;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final FirebaseApp app;
    private final FirebaseAuth auth;
    private final com.google.firebase.appcheck.FirebaseAppCheck appCheck;
    private final CredentialManager cm;
    private volatile int generation=0;
    private boolean unlocked=false,busy=false;
    private long lastRefresh=-60_000;
    private CancellationSignal cancel;
    private volatile HttpsURLConnection activeConnection;

    public ProductionOwnerAdapter(Activity activity,ProductionOwnerConfig cfg,String approvedOwnerEmail){
        if(!OwnerConfig.PACKAGE.equals(activity.getPackageName())||cfg==null)throw new IllegalStateException("Özel sahip yapılandırması eksik");
        this.activity=activity;this.cfg=cfg;
        FirebaseOptions options=new FirebaseOptions.Builder().setApplicationId(ProductionOwnerConfig.APP).setProjectId(ProductionOwnerConfig.PROJECT).setApiKey(cfg.apiKey).setGcmSenderId(ProductionOwnerConfig.NUMBER).setDatabaseUrl(ProductionOwnerConfig.DB).build();
        app=FirebaseApp.initializeApp(activity.getApplicationContext(),options,"fkPanelProductionOwner");
        app.setDataCollectionDefaultEnabled(false);
        appCheck=com.google.firebase.appcheck.FirebaseAppCheck.getInstance(app);
        appCheck.installAppCheckProviderFactory(com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory.getInstance());
        appCheck.setTokenAutoRefreshEnabled(false);
        auth=FirebaseAuth.getInstance(app); 
        FirebaseUser saved=auth.getCurrentUser();
        this.ownerEmail=approvedOwnerEmail!=null?approvedOwnerEmail:(saved!=null&&saved.isEmailVerified()&&!saved.isAnonymous()?saved.getEmail():null);
        if(approvedOwnerEmail!=null)auth.signOut();
        cm=CredentialManager.create(activity);
    }
    public boolean hasSavedSession(){FirebaseUser u=auth.getCurrentUser();return ownerEmail!=null&&u!=null&&u.isEmailVerified()&&!u.isAnonymous()&&ownerEmail.equalsIgnoreCase(u.getEmail());}
    // Integrator must call AFTER successful local biometric/PIN only. Not a remote authentication shortcut.
    public void onLocalUnlock(){unlocked=true;}
    public void onLocalLock(){
        unlocked=false;generation++;busy=false;
        if(cancel!=null)cancel.cancel();cancel=null;
        HttpsURLConnection h=activeConnection;if(h!=null)h.disconnect();
        auth.signOut();
        // UI clears its aggregate view immediately; stale callbacks are suppressed by generation.
    }
    public void close(){onLocalLock();worker.shutdownNow();app.delete();}
    // Normal activity teardown or an APK upgrade must not log out an existing Firebase owner.
    // No data can be read again until Android credential unlock and a fresh verified UID marker.
    public void closeForRecreation(){
        unlocked=false;generation++;busy=false;
        if(cancel!=null)cancel.cancel();cancel=null;
        HttpsURLConnection h=activeConnection;if(h!=null)h.disconnect();
        worker.shutdownNow();app.delete();
    }
    private boolean session(int serial){return unlocked&&generation==serial&&!activity.isFinishing();}
    public void signIn(AuthCallback cb){
        if(!unlocked||busy||ownerEmail==null){cb.result(false,false,"Önce yerel kilidi açın");return;}
        busy=true;final int serial=generation;
        cancel=new CancellationSignal();
        GetGoogleIdOption google=new GetGoogleIdOption.Builder().setServerClientId(cfg.webClient).setFilterByAuthorizedAccounts(false).setAutoSelectEnabled(false).build();
        GetCredentialRequest req=new GetCredentialRequest.Builder().addCredentialOption(google).build();
        cm.getCredentialAsync(activity,req,cancel,(command)->activity.runOnUiThread(command),new CredentialManagerCallback<GetCredentialResponse,GetCredentialException>(){
            public void onError(GetCredentialException err){if(session(serial)){busy=false;cb.result(false,false,"Google girişi tamamlanmadı");}}
            public void onResult(GetCredentialResponse response){
              if(!session(serial))return;
              try{
                if(!(response.getCredential() instanceof CustomCredential)||!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(response.getCredential().getType()))throw new SecurityException();
                GoogleIdTokenCredential g=GoogleIdTokenCredential.createFrom(((CustomCredential)response.getCredential()).getData());
                if(!ownerEmail.equalsIgnoreCase(g.getId()))throw new SecurityException();
                auth.signInWithCredential(GoogleAuthProvider.getCredential(g.getIdToken(),null)).addOnCompleteListener(activity,t->{
                  if(!session(serial)){auth.signOut();return;}
                  busy=false;
                  FirebaseUser user=auth.getCurrentUser();
                  if(!t.isSuccessful()||user==null||!user.isEmailVerified()||!ownerEmail.equalsIgnoreCase(user.getEmail())||user.isAnonymous()){
                     auth.signOut();cb.result(false,false,"Yetkili sahip doğrulanamadı");return;
                  }
                  // Before console verifies immutable UID, no database request is allowed.
                  cb.result(true,true,"Sahip hesabı doğrulandı · sunucu kimlik yetkisi denetlenmeli");
                });
              } catch(Exception e){auth.signOut();if(session(serial)){busy=false;cb.result(false,false,"Sahip kimliği eşleşmiyor");}}
            }
        });
    }
    public void refreshPlay(ResultCallback cb){
        final FirebaseUser user=auth.getCurrentUser();final int serial=generation;
        if(!unlocked||busy||ownerEmail==null||user==null||!ownerEmail.equalsIgnoreCase(user.getEmail())||!user.isEmailVerified()) {cb.result(Collections.emptyMap(),false,"Özel sahip bağlantısı yok");return;}
        long elapsed=SystemClock.elapsedRealtime();
        if(elapsed-lastRefresh<55_000){cb.result(Collections.emptyMap(),false,"Bir dakika sonra yeniden deneyin");return;}
        busy=true;lastRefresh=elapsed;
        user.getIdToken(true).addOnCompleteListener(activity,t->{
          if(!session(serial))return;
          if(!t.isSuccessful()||t.getResult()==null){busy=false;cb.result(Collections.emptyMap(),false,"Bağlantı kurulamadı; oturum korunuyor, biraz sonra yeniden denenecek");return;}
          if(!"google.com".equals(t.getResult().getSignInProvider())||t.getResult().getToken()==null){busy=false;auth.signOut();cb.result(Collections.emptyMap(),false,"Sahip oturumu doğrulanamadı");return;}
          final String token=t.getResult().getToken();
          appCheck.getAppCheckToken(false).addOnCompleteListener(activity,att->{
          if(!session(serial))return;
          if(!att.isSuccessful()||att.getResult()==null||att.getResult().getToken()==null||!att.getResult().getToken().matches("[A-Za-z0-9_-]+[.][A-Za-z0-9_-]+[.][A-Za-z0-9_-]+")||att.getResult().getExpireTimeMillis()<=System.currentTimeMillis()){
            busy=false; cb.result(Collections.emptyMap(),false,"Cihaz Play Integrity doğrulaması tamamlanmadı.");return;
          }
          final String appToken=att.getResult().getToken();
          worker.execute(()->{
            Map<String,Counts> out=new LinkedHashMap<>();
            try{if(!verifyOwnerAccess(token,appToken,serial))throw new SecurityException();}
            catch(Exception blocked){activity.runOnUiThread(()->{if(session(serial)){busy=false;cb.result(Collections.emptyMap(),false,"Play sahibi giriş yaptı; özel Firebase UID yetkisi henüz doğrulanmadı.");}});return;}
            int cleanupBudget=24;
            for(String slug:OwnerCountCore.SLUGS){
               if(generation!=serial)break;
               try{
                 Reply l=read("lastSeen",slug,token,appToken,serial);
                 // Rules enforce the seven-day stale-only delete and claim removal
                 // even when a device resumes between this observation and deletion.
                 if(l.values!=null&&cleanupBudget>0){
                   for(Map.Entry<String,?> e:l.values.entrySet()){
                     if(cleanupBudget<=0||generation!=serial)break;
                     Object value=e.getValue();String uid=e.getKey();
                     if(value instanceof Number&&((Number)value).longValue()<l.serverMillis-604800000L&&uid.matches("[A-Za-z0-9_-]{8,128}")){
                       cleanupBudget--;
                       if(deleteStale("lastSeen/"+slug+"/"+uid,token,appToken,serial))
                         deleteStale("installApp/"+uid,token,appToken,serial);
                     }
                   }
                 }
                 // Açılış kayıtları: yeni sürümler her açılışta bir kayıt yazar. Kural yoksa veya okunamazsa yalnız telefon sayısı gösterilir.
                 Long oNow=null,oToday=null,o7=null;
                 try{
                   Reply o=read("opens",slug,token,appToken,serial);
                   if(o.values!=null&&cleanupBudget>0){
                     for(Map.Entry<String,?> e:o.values.entrySet()){
                       if(!(e.getValue() instanceof Map)||!e.getKey().matches("[A-Za-z0-9_-]{8,128}"))continue;
                       for(Map.Entry<?,?> x:((Map<?,?>)e.getValue()).entrySet()){
                         if(cleanupBudget<=0||generation!=serial)break;
                         if(x.getValue() instanceof Number&&((Number)x.getValue()).longValue()<o.serverMillis-604800000L&&String.valueOf(x.getKey()).matches("[A-Za-z0-9_-]{8,40}")){cleanupBudget--;deleteStale("opens/"+slug+"/"+e.getKey()+"/"+x.getKey(),token,appToken,serial);}
                       }
                     }
                   }
                   long sm=o.serverMillis;
                   oNow=OwnerCountCore.opens(o.values,sm-OwnerCountCore.WINDOW_MS,sm);oToday=OwnerCountCore.opens(o.values,OwnerCountCore.istanbulMidnight(sm),sm);o7=OwnerCountCore.opens(o.values,sm-604800000L,sm);
                 }catch(Exception noOpens){/* açılış kaydı kuralı yok veya okunamadı */}
                 Long total=OwnerCountCore.retainedPlay(l.values,l.serverMillis);
                 if(total==null){out.put(slug,new Counts(null,null,null,null,oNow,oToday,o7,l.serverMillis));continue;}
                 out.put(slug,new Counts(OwnerCountCore.recentPlay(l.values,l.serverMillis),OwnerCountCore.today(l.values,l.serverMillis),total,OwnerCountCore.latest(l.values,l.serverMillis),oNow,oToday,o7,l.serverMillis));
               }catch(Exception ignored){/* no credential, URL, pseudonym or exception logs */}
            }
            activity.runOnUiThread(()->{if(session(serial)){busy=false;cb.result(Collections.unmodifiableMap(out),true,"Sahip erişimi doğrulandı · geçerli cihaz belirteci alındı · izinli Play kurulumları");}});
          });
          });
        });
    }
    private boolean verifyOwnerAccess(String token,String appToken,int serial)throws Exception{
        if(generation!=serial)return false;
        URL url=new URL(ProductionOwnerConfig.DB+"/v1/ownerAccess.json?auth="+URLEncoder.encode(token,"UTF-8"));
        HttpsURLConnection h=(HttpsURLConnection)url.openConnection();activeConnection=h;
        if(generation!=serial){h.disconnect();activeConnection=null;return false;}
        h.setInstanceFollowRedirects(false);h.setUseCaches(false);h.setConnectTimeout(5000);h.setReadTimeout(6000);h.setRequestMethod("GET");h.setRequestProperty("Cache-Control","no-store");h.setRequestProperty("X-Firebase-AppCheck",appToken);
        try{
          if(h.getResponseCode()!=200 || h.getHeaderFieldDate("Date",-1L)<=0 || generation!=serial)return false;
          ByteArrayOutputStream b=new ByteArrayOutputStream();
          try(InputStream in=h.getInputStream()){byte[] a=new byte[32];for(int n;(n=in.read(a))!=-1;){if(b.size()+n>32)return false;b.write(a,0,n);}}
          return generation==serial&&"true".equals(b.toString("UTF-8").trim());
        }finally{h.disconnect();activeConnection=null;}
    }
    private boolean deleteStale(String path,String authToken,String appToken,int serial){
        if(generation!=serial || !path.matches("(lastSeen/(arena|derbi|fspeed|resetnight|empires|apex|ftv|testpro)/|installApp/)[A-Za-z0-9_-]{8,128}|opens/(arena|derbi|fspeed|resetnight|empires|apex|ftv|testpro)/[A-Za-z0-9_-]{8,128}/[A-Za-z0-9_-]{8,40}"))return false;
        HttpsURLConnection h=null;
        try{
            URL url=new URL(ProductionOwnerConfig.DB+"/v1/play/"+path+".json?auth="+URLEncoder.encode(authToken,"UTF-8"));
            h=(HttpsURLConnection)url.openConnection();activeConnection=h;
            if(generation!=serial)return false;
            h.setInstanceFollowRedirects(false);h.setUseCaches(false);h.setConnectTimeout(4000);h.setReadTimeout(5000);h.setRequestMethod("DELETE");h.setRequestProperty("Cache-Control","no-store");h.setRequestProperty("X-Firebase-AppCheck",appToken);
            int status=h.getResponseCode();return generation==serial&&(status==200||status==204);
        }catch(Exception ignored){return false;}finally{if(h!=null)h.disconnect();activeConnection=null;}
    }
    static final class Reply{Map<String,?> values;long serverMillis;}
    // RTDB REST Firebase ID token auth query. Hard-coded TLS host; no redirect, no cache, no URL/token logging.
    private Reply read(String node,String slug,String token,String appToken,int serial)throws Exception{
        if(!"lastSeen".equals(node)&&!"opens".equals(node))throw new SecurityException();
        if(generation!=serial)throw new IOException("Locked");
        if(!Arrays.asList(OwnerCountCore.SLUGS).contains(slug))throw new SecurityException();
        URL url=new URL(ProductionOwnerConfig.DB+"/v1/play/"+node+"/"+slug+".json?auth="+URLEncoder.encode(token,"UTF-8"));
        HttpsURLConnection h=(HttpsURLConnection)url.openConnection();
        activeConnection=h;
        if(generation!=serial){h.disconnect();activeConnection=null;throw new IOException("Locked");}
        h.setInstanceFollowRedirects(false);h.setUseCaches(false);h.setConnectTimeout(5000);h.setReadTimeout(6000);h.setRequestMethod("GET");h.setRequestProperty("Cache-Control","no-store");h.setRequestProperty("X-Firebase-AppCheck",appToken);
        try{
          if(h.getResponseCode()!=200)throw new IOException("Measurement unavailable");
          long server=h.getHeaderFieldDate("Date",-1L);
          if(server<=0)throw new IOException("Server time unavailable");
          ByteArrayOutputStream buf=new ByteArrayOutputStream();
          try(InputStream in=h.getInputStream()){byte[] bytes=new byte[4096];for(int got;(got=in.read(bytes))!=-1;){if(buf.size()+got>1048576)throw new IOException("Response too large");buf.write(bytes,0,got);}}
          String data=buf.toString("UTF-8").trim();
          Reply r=new Reply();r.serverMillis=server;
          r.values="null".equals(data)?null:parse(new JSONObject(data));return r;
        }finally{h.disconnect();activeConnection=null;}
    }
    private static Map<String,?> parse(JSONObject object)throws Exception {
        Map<String,Object> result=new HashMap<>();Iterator<String> keys=object.keys();while(keys.hasNext()){String k=keys.next();Object v=object.get(k);if(v instanceof JSONObject) v=parse((JSONObject)v);result.put(k,v);}return result;
    }
}
