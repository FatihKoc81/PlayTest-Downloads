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

/** Source candidate: opt-in owner-only test metrics. Not production dashboard/credentials. */
public final class OwnerFirebaseAdapter {
    public interface AuthCallback {void result(boolean signedIn,boolean bindingPending,String safeMessage);}
    public interface ResultCallback {void result(Map<String,Counts> counts,boolean verified,String safeMessage);}
    public static final class Counts {
       public final Long current,today,total;public final long sourceTime; public final String label="QA · izinli kurulum";
       Counts(Long current,Long today,Long total,long sourceTime){this.current=current;this.today=today;this.total=total;this.sourceTime=sourceTime;}
    }
    private final Activity activity;
    private final String ownerEmail;
    private final OwnerConfig cfg;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final FirebaseApp app;
    private final FirebaseAuth auth;
    private final CredentialManager cm;
    private volatile int generation=0;
    private boolean unlocked=false,busy=false;
    private long lastRefresh=-60_000;
    private CancellationSignal cancel;
    private volatile HttpsURLConnection activeConnection;

    public OwnerFirebaseAdapter(Activity activity,OwnerConfig cfg,String approvedOwnerEmail){
        if(!OwnerConfig.PACKAGE.equals(activity.getPackageName())||cfg==null)throw new IllegalStateException("Özel sahip yapılandırması eksik");
        this.activity=activity;this.cfg=cfg;
        FirebaseOptions options=new FirebaseOptions.Builder().setApplicationId(OwnerConfig.APP).setProjectId(OwnerConfig.PROJECT).setApiKey(cfg.apiKey).setGcmSenderId(OwnerConfig.NUMBER).setDatabaseUrl(OwnerConfig.DB).build();
        app=FirebaseApp.initializeApp(activity.getApplicationContext(),options,"fkPanelOwner");
        app.setDataCollectionDefaultEnabled(false);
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
    public void refreshQA(ResultCallback cb){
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
          worker.execute(()->{
            Map<String,Counts> out=new LinkedHashMap<>();
            try{if(!verifyOwnerAccess(token,serial))throw new SecurityException();}
            catch(Exception blocked){activity.runOnUiThread(()->{if(session(serial)){busy=false;cb.result(Collections.emptyMap(),false,"Sahip hesabı giriş yaptı; özel Firebase UID yetkisi henüz doğrulanmadı.");}});return;}
            for(String slug:OwnerCountCore.SLUGS){
               if(generation!=serial)break;
               try{
                 Reply p=read("presence",slug,token,serial);
                 if(generation!=serial)break;
                 Reply l=read("lastSeen",slug,token,serial);
                 if(Math.abs(p.serverMillis-l.serverMillis)>120000L)continue;
                 Long total=OwnerCountCore.retained(l.values,l.serverMillis);
                 if(total==null){out.put(slug,new Counts(null,null,null,Math.min(p.serverMillis,l.serverMillis)));continue;}
                 Long current=p.values==null?0L:OwnerCountCore.current(p.values,p.serverMillis);
                 out.put(slug,new Counts(current,OwnerCountCore.today(l.values,l.serverMillis),total,Math.min(p.serverMillis,l.serverMillis)));
               }catch(Exception ignored){/* no credential, URL, pseudonym or exception logs */}
            }
            activity.runOnUiThread(()->{if(session(serial)){busy=false;cb.result(Collections.unmodifiableMap(out),true,"Sahip erişimi doğrulandı · QA ölçümleri, gerçek Play kullanıcıları değil");}});
          });
        });
    }
    private boolean verifyOwnerAccess(String token,int serial)throws Exception{
        if(generation!=serial)return false;
        URL url=new URL(OwnerConfig.DB+"/v1/ownerAccess.json?auth="+URLEncoder.encode(token,"UTF-8"));
        HttpsURLConnection h=(HttpsURLConnection)url.openConnection();activeConnection=h;
        if(generation!=serial){h.disconnect();activeConnection=null;return false;}
        h.setInstanceFollowRedirects(false);h.setUseCaches(false);h.setConnectTimeout(5000);h.setReadTimeout(6000);h.setRequestMethod("GET");h.setRequestProperty("Cache-Control","no-store");
        try{
          if(h.getResponseCode()!=200 || h.getHeaderFieldDate("Date",-1L)<=0 || generation!=serial)return false;
          ByteArrayOutputStream b=new ByteArrayOutputStream();
          try(InputStream in=h.getInputStream()){byte[] a=new byte[32];for(int n;(n=in.read(a))!=-1;){if(b.size()+n>32)return false;b.write(a,0,n);}}
          return generation==serial&&"true".equals(b.toString("UTF-8").trim());
        }finally{h.disconnect();activeConnection=null;}
    }
    static final class Reply{Map<String,?> values;long serverMillis;}
    // RTDB REST Firebase ID token auth query. Hard-coded TLS host; no redirect, no cache, no URL/token logging.
    private Reply read(String kind,String slug,String token,int serial)throws Exception{
        if(generation!=serial)throw new IOException("Locked");
        if(!Arrays.asList(OwnerCountCore.SLUGS).contains(slug)||!Arrays.asList("presence","lastSeen").contains(kind))throw new SecurityException();
        URL url=new URL(OwnerConfig.DB+"/v1/test/"+kind+"/"+slug+".json?auth="+URLEncoder.encode(token,"UTF-8"));
        HttpsURLConnection h=(HttpsURLConnection)url.openConnection();
        activeConnection=h;
        if(generation!=serial){h.disconnect();activeConnection=null;throw new IOException("Locked");}
        h.setInstanceFollowRedirects(false);h.setUseCaches(false);h.setConnectTimeout(5000);h.setReadTimeout(6000);h.setRequestMethod("GET");h.setRequestProperty("Cache-Control","no-store");
        try{
          if(h.getResponseCode()!=200)throw new IOException("Measurement unavailable");
          long server=h.getHeaderFieldDate("Date",-1L);
          if(server<=0)throw new IOException("Server time unavailable");
          ByteArrayOutputStream buf=new ByteArrayOutputStream();
          try(InputStream in=h.getInputStream()){byte[] bytes=new byte[4096];for(int got;(got=in.read(bytes))!=-1;){if(buf.size()+got>262144)throw new IOException("Response too large");buf.write(bytes,0,got);}}
          String data=buf.toString("UTF-8").trim();
          Reply r=new Reply();r.serverMillis=server;
          r.values="null".equals(data)?null:parse(new JSONObject(data));return r;
        }finally{h.disconnect();activeConnection=null;}
    }
    private static Map<String,?> parse(JSONObject object)throws Exception {
        Map<String,Object> result=new HashMap<>();Iterator<String> keys=object.keys();while(keys.hasNext()){String k=keys.next();Object v=object.get(k);if(v instanceof JSONObject) v=parse((JSONObject)v);result.put(k,v);}return result;
    }
}
