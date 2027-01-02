package com.fatihkoc.playpanel.owner;

import android.app.Activity;
import android.os.SystemClock;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;

/**
 * Separate email/password review project: scoped, read-only, only an authenticated
 * server response containing null proves an empty workspace. No production project,
 * data, Google owner identity, App Check token, or mutation capability is used here.
 */
public final class ReviewWorkspaceAdapter {
    public interface Callback { void result(boolean signed,boolean verified,String status); }
    private final Activity activity;
    private final ReviewWorkspaceConfig cfg;
    private final FirebaseApp app;
    private final FirebaseAuth auth;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private volatile boolean closed=false;
    private volatile HttpsURLConnection active;
    private boolean busy=false;
    private long lastAttempt=-10000L;

    public ReviewWorkspaceAdapter(Activity activity,ReviewWorkspaceConfig cfg){
        if(cfg==null||!OwnerConfig.PACKAGE.equals(activity.getPackageName()))throw new SecurityException();
        this.activity=activity;
        this.cfg=cfg;
        FirebaseOptions options=new FirebaseOptions.Builder()
            .setApplicationId(ReviewWorkspaceConfig.APP).setProjectId(ReviewWorkspaceConfig.PROJECT)
            .setApiKey(cfg.apiKey).setGcmSenderId(ReviewWorkspaceConfig.NUMBER)
            .setDatabaseUrl(ReviewWorkspaceConfig.DB).build();
        app=FirebaseApp.initializeApp(activity.getApplicationContext(),options,"fkPanelIsolatedReview");
        auth=FirebaseAuth.getInstance(app);
        auth.signOut(); // No reuse of a previous session; reviewer explicitly logs in.
    }

    public void signIn(String email,String password,Callback cb){
        if(closed||busy)return;
        busy=true;
        auth.signInWithEmailAndPassword(email,password).addOnCompleteListener(activity,result->{
            if(closed)return;
            FirebaseUser user=auth.getCurrentUser();
            if(!result.isSuccessful()||user==null||user.isAnonymous()||user.getEmail()==null||!email.equalsIgnoreCase(user.getEmail())){
                auth.signOut();busy=false;cb.result(false,false,"İnceleme hesabıyla giriş tamamlanamadı.");
                return;
            }
            busy=false;refresh(cb);
        });
    }
    public void refresh(Callback cb){
        if(closed||busy)return;
        FirebaseUser user=auth.getCurrentUser();
        if(user==null||user.isAnonymous()||user.getEmail()==null){cb.result(false,false,"İnceleme oturumu yok.");return;}
        String uid=user.getUid();
        if(uid==null||!uid.matches("[A-Za-z0-9_-]{1,128}")){auth.signOut();cb.result(false,false,"İnceleme kimliği geçersiz.");return;}
        long now=SystemClock.elapsedRealtime();
        if(now-lastAttempt<3000L){cb.result(true,false,"Biraz sonra yeniden deneyin.");return;}
        lastAttempt=now;busy=true;
        user.getIdToken(true).addOnCompleteListener(activity,task->{
            if(closed)return;
            if(!task.isSuccessful()||task.getResult()==null||task.getResult().getToken()==null||
               !"password".equals(task.getResult().getSignInProvider())){
                auth.signOut();busy=false;cb.result(false,false,"İnceleme hesap oturumu doğrulanamadı.");return;
            }
            final String idToken=task.getResult().getToken();
            io.execute(()->{
                boolean allowed=false,empty=false;
                String state;
                try{
                    allowed="true".equals(read("reviewAccess/"+uid,idToken));
                    if(!allowed)state="İnceleme hesabının bu çalışma alanı için yetkisi yok.";
                    else{
                        empty="null".equals(read("review/v1/workspaces/"+uid+"/snapshot",idToken));
                        state=empty?"Gerçek inceleme sunucusu doğrulandı: bu çalışma alanında ölçüm kaydı yok.":"İnceleme alanı boş değil; güvenlik nedeniyle veri gösterilmedi.";
                    }
                }catch(Exception denied){
                    state="İnceleme sunucu bağlantısı doğrulanamadı; veri gösterilmedi.";
                }
                final boolean authorised=allowed,verified=empty;
                final String message=state;
                activity.runOnUiThread(()->{
                    if(closed)return;
                    busy=false;
                    if(!authorised){auth.signOut();cb.result(false,false,message);}
                    else cb.result(true,verified,message);
                });
            });
        });
    }

    private String read(String path,String idToken)throws Exception{
        // The only paths permitted from this class are the caller's own review marker
        // and own isolated workspace. The HTTP method is always GET.
        if(closed||!path.matches("(reviewAccess/[A-Za-z0-9_-]{1,128}|review/v1/workspaces/[A-Za-z0-9_-]{1,128}/snapshot)"))throw new SecurityException();
        URL url=new URL(ReviewWorkspaceConfig.DB+"/"+path+".json?auth="+URLEncoder.encode(idToken,"UTF-8"));
        HttpsURLConnection conn=(HttpsURLConnection)url.openConnection();
        active=conn;
        if(closed){conn.disconnect();active=null;throw new SecurityException();}
        conn.setInstanceFollowRedirects(false);conn.setUseCaches(false);conn.setConnectTimeout(5000);conn.setReadTimeout(6000);
        conn.setRequestMethod("GET");conn.setRequestProperty("Cache-Control","no-store");
        try{
            if(conn.getResponseCode()!=200||conn.getHeaderFieldDate("Date",-1L)<=0||closed)throw new SecurityException();
            ByteArrayOutputStream buffer=new ByteArrayOutputStream();
            try(InputStream in=conn.getInputStream()){byte[] b=new byte[64];for(int n;(n=in.read(b))!=-1;){if(buffer.size()+n>128||closed)throw new SecurityException();buffer.write(b,0,n);}}
            if(closed)throw new SecurityException();
            return buffer.toString("UTF-8").trim();
        } finally {conn.disconnect();active=null;}
    }

    public void close(){
        if(closed)return;
        closed=true;
        HttpsURLConnection conn=active;
        if(conn!=null)conn.disconnect();
        io.shutdownNow();
        try{auth.signOut();}finally{app.delete();}
    }
}
