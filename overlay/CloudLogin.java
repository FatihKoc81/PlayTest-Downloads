package com.fatihkoc.testersqajournal;

import android.app.Activity;
import android.os.CancellationSignal;
import android.util.Patterns;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/** Actual Firebase Authentication. This app never stores, logs or transmits passwords itself. */
final class CloudLogin {
    static final String PACKAGE="com.fatihkoc.testersqajournal.testbuild";
    static final String APP_NAME="test-pro-plus-qa-auth";
    static final String CONFIG_ASSET="testpro-google-services.json";
    private final Activity activity;
    private FirebaseAuth auth;
    private CredentialManager credentials;
    private String webClientId="";
    private boolean verified=false;
    interface Done {void ok();void error(String code);}
    CloudLogin(Activity a){activity=a;initialize();}
    private void initialize(){
        if(!PACKAGE.equals(activity.getPackageName()))return;
        try(InputStream in=activity.getAssets().open(CONFIG_ASSET)){
            ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] block=new byte[4096];int n;
            while((n=in.read(block))!=-1){b.write(block,0,n);if(b.size()>65536)throw new IOException("config");}
            JSONObject json=new JSONObject(new String(b.toByteArray(),StandardCharsets.UTF_8));
            JSONObject project=json.getJSONObject("project_info");
            String id=project.getString("project_id");
            // The separate approved project must never be the old PlayTest or metrics project.
            if(!id.equals(APP_NAME))throw new SecurityException("wrong project");
            JSONArray clients=json.getJSONArray("client");JSONObject client=null;
            for(int i=0;i<clients.length();i++){JSONObject v=clients.getJSONObject(i);if(PACKAGE.equals(v.getJSONObject("client_info").getJSONObject("android_client_info").getString("package_name"))){if(client!=null)throw new SecurityException("duplicate client");client=v;}}
            if(client==null)throw new SecurityException("wrong package");
            String appId=client.getJSONObject("client_info").getString("mobilesdk_app_id");
            String apiKey=client.getJSONArray("api_key").getJSONObject(0).getString("current_key");
            if(!"1:519832079049:android:559126ba4b653b60e19b18".equals(appId)||apiKey.isEmpty())throw new SecurityException("missing config");
            JSONArray oauth=client.optJSONArray("oauth_client");
            if(oauth!=null)for(int i=0;i<oauth.length();i++){JSONObject v=oauth.getJSONObject(i);if(v.optInt("client_type")==3){String candidate=v.optString("client_id");if(candidate.endsWith(".apps.googleusercontent.com"))webClientId=candidate;}}
            FirebaseOptions options=new FirebaseOptions.Builder().setApplicationId(appId).setApiKey(apiKey).setProjectId(id).setGcmSenderId(project.getString("project_number")).build();
            FirebaseApp app;
            try{app=FirebaseApp.getInstance(APP_NAME);}catch(IllegalStateException notInitialized){app=FirebaseApp.initializeApp(activity,options,APP_NAME);}
            if(app==null||!id.equals(app.getOptions().getProjectId())||!appId.equals(app.getOptions().getApplicationId()))throw new SecurityException("app mismatch");
            auth=FirebaseAuth.getInstance(app);
            credentials=CredentialManager.create(activity);
        }catch(Exception e){auth=null;credentials=null;webClientId="";verified=false;}
    }
    boolean configured(){return auth!=null;}
    boolean googleConfigured(){return configured()&&credentials!=null&&!webClientId.isEmpty();}
    boolean hasCachedUser(){return configured()&&auth.getCurrentUser()!=null;}
    boolean signedIn(){return verified&&hasCachedUser();}
    String email(){return signedIn()?nonNull(auth.getCurrentUser().getEmail()):"";}
    String alias(){if(!signedIn())return "";FirebaseUser user=auth.getCurrentUser();String name=nonNull(user.getDisplayName());return name.isEmpty()?email():name;}
    boolean emailVerified(){return signedIn()&&auth.getCurrentUser().isEmailVerified();}
    private static String nonNull(String v){return v==null?"":v;}
    static boolean validEmail(String s){return s!=null&&s.length()<=254&&Patterns.EMAIL_ADDRESS.matcher(s).matches();}
    static boolean validAlias(String s){return s!=null&&s.trim().length()>=3&&s.trim().length()<=20;}
    static boolean validPassword(String s){return s!=null&&s.length()>=8&&s.length()<=100;}
    private static String error(Throwable e){
        if(e instanceof FirebaseAuthWeakPasswordException)return "weak_password";
        if(e instanceof FirebaseAuthUserCollisionException)return "collision";
        if(e instanceof FirebaseAuthInvalidCredentialsException)return "invalid";
        return "service";
    }
    private void verify(Done done){
        verified=false;
        if(!configured()||auth.getCurrentUser()==null){done.error("not_signed_in");return;}
        FirebaseUser user=auth.getCurrentUser();
        user.reload().addOnCompleteListener(activity,t->{
            if(!t.isSuccessful()){done.error(error(t.getException()));return;}
            user.getIdToken(true).addOnCompleteListener(activity,token->{
                if(token.isSuccessful()&&token.getResult()!=null&&token.getResult().getToken()!=null&&auth.getCurrentUser()!=null&&user.getUid().equals(auth.getCurrentUser().getUid())){verified=true;done.ok();}
                else done.error("verify");
            });
        });
    }
    void refresh(Done done){verify(done);}
    void register(String email,String password,Done done){
        if(!configured()){done.error("config");return;}if(!validEmail(email)||!validPassword(password)){done.error("validation");return;}
        auth.createUserWithEmailAndPassword(email,password).addOnCompleteListener(activity,t->{
            if(!t.isSuccessful()||auth.getCurrentUser()==null){done.error(error(t.getException()));return;}
            // Account identity is Firebase UID; no nickname is required for registration.
            verify(done);
        });
    }
    void signIn(String email,String password,Done done){
        if(!configured()){done.error("config");return;}if(!validEmail(email)||!validPassword(password)){done.error("validation");return;}
        auth.signInWithEmailAndPassword(email,password).addOnCompleteListener(activity,t->{if(t.isSuccessful())verify(done);else done.error(error(t.getException()));});
    }
    void reset(String email,Done done){
        if(!configured()){done.error("config");return;}if(!validEmail(email)){done.error("validation");return;}
        auth.sendPasswordResetEmail(email).addOnCompleteListener(activity,t->{if(t.isSuccessful())done.ok();else done.error("reset");});
    }
    void sendVerification(Done done){
        if(!signedIn()){done.error("not_signed_in");return;}
        auth.getCurrentUser().sendEmailVerification().addOnCompleteListener(activity,t->{if(t.isSuccessful())done.ok();else done.error("service");});
    }
    void google(Done done){
        if(!googleConfigured()){done.error("google_config");return;}
        try{
            byte[] n=new byte[32];new SecureRandom().nextBytes(n);String nonce=Base64.getUrlEncoder().withoutPadding().encodeToString(n);
            GetCredentialRequest request=new GetCredentialRequest.Builder().addCredentialOption(new GetSignInWithGoogleOption.Builder(webClientId).setNonce(nonce).build()).build();
            credentials.getCredentialAsync(activity,request,new CancellationSignal(),activity::runOnUiThread,new CredentialManagerCallback<GetCredentialResponse,GetCredentialException>(){
                @Override public void onResult(GetCredentialResponse r){
                    try{
                        Credential c=r.getCredential();
                        if(!(c instanceof CustomCredential)||!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType())){done.error("google_invalid");return;}
                        String token=GoogleIdTokenCredential.createFrom(c.getData()).getIdToken();
                        // SDK exchanges the Google credential with this exact Firebase project.
                        auth.signInWithCredential(GoogleAuthProvider.getCredential(token,null)).addOnCompleteListener(activity,t->{if(t.isSuccessful())verify(done);else done.error(error(t.getException()));});
                    }catch(Exception e){done.error("google_invalid");}
                }
                @Override public void onError(GetCredentialException e){done.error(e instanceof GetCredentialCancellationException?"cancel":e instanceof NoCredentialException?"no_account":"google_error");}
            });
        }catch(RuntimeException e){done.error("google_error");}
    }
    void logout(){verified=false;if(configured())auth.signOut();}
}
