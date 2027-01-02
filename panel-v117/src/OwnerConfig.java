package com.fatihkoc.playpanel.owner;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Accept only the genuine isolated owner application's ordinary SDK configuration. */
public final class OwnerConfig {
    public static final String PROJECT="fk-play-panel-metrics";
    public static final String NUMBER="788632413048";
    public static final String PACKAGE="com.fatihkoc.fkpanel";
    public static final String HOST="fk-play-panel-metrics-default-rtdb.europe-west1.firebasedatabase.app";
    public static final String DB="https://"+HOST;
    public final String apiKey, webClient, appId;
    private OwnerConfig(String key,String client,String app) {apiKey=key;webClient=client;appId=app;}
    private static Set<String> signerSha1(Context context) throws Exception {
        if(!PACKAGE.equals(context.getPackageName())) throw new SecurityException("Paket eşleşmiyor");
        PackageManager pm=context.getPackageManager();
        PackageInfo info=pm.getPackageInfo(PACKAGE,Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
        Signature[] certs=Build.VERSION.SDK_INT>=28?info.signingInfo.getApkContentsSigners():info.signatures;
        Set<String> result=new HashSet<>();
        for(Signature cert:certs) {
            StringBuilder value=new StringBuilder();
            for(byte b:MessageDigest.getInstance("SHA-1").digest(cert.toByteArray())) value.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            result.add(value.toString());
        }
        if(result.isEmpty())throw new SecurityException("İmza bilgisi eksik");
        return result;
    }
    public static OwnerConfig parse(String raw,Context context) throws Exception {
        if(raw==null || raw.length()>131072) throw new IllegalArgumentException("SDK yapılandırması eksik");
        JSONObject root=new JSONObject(raw);
        if(root.has("private_key")||root.has("client_secret")||root.has("type")) throw new IllegalArgumentException("Yönetici dosyası kabul edilmez");
        JSONObject info=root.getJSONObject("project_info");
        if(!PROJECT.equals(info.getString("project_id"))||!NUMBER.equals(info.getString("project_number"))||!DB.equals(info.getString("firebase_url"))) throw new IllegalArgumentException("Proje eşleşmiyor");
        Set<String> signers=signerSha1(context);
        JSONArray clients=root.getJSONArray("client");
        OwnerConfig found=null;
        for(int i=0;i<clients.length();i++){
            JSONObject c=clients.getJSONObject(i), ci=c.getJSONObject("client_info");
            if(!PACKAGE.equals(ci.getJSONObject("android_client_info").getString("package_name"))) continue;
            String app=ci.getString("mobilesdk_app_id");
            if(!app.matches("1:"+NUMBER+":android:[0-9a-f]+")||found!=null) throw new IllegalArgumentException("SDK uygulaması eşleşmiyor");
            JSONArray keys=c.getJSONArray("api_key");
            if(keys.length()!=1) throw new IllegalArgumentException("SDK anahtarı belirsiz");
            String key=keys.getJSONObject(0).getString("current_key");
            if(!key.matches("AIza[A-Za-z0-9_-]{30,60}")) throw new IllegalArgumentException("SDK anahtarı geçersiz");
            String web=null; boolean signed=false;
            JSONArray oauth=c.getJSONArray("oauth_client");
            for(int j=0;j<oauth.length();j++){
                JSONObject o=oauth.getJSONObject(j);
                int type=o.getInt("client_type");
                if(type==3){String w=o.getString("client_id");if(!w.matches("[A-Za-z0-9.-]+[.]apps[.]googleusercontent[.]com")||web!=null&&!web.equals(w))throw new IllegalArgumentException("Web istemcisi belirsiz");web=w;}
                if(type==1){JSONObject android=o.getJSONObject("android_info");
                    signed |= PACKAGE.equals(android.getString("package_name")) && signers.contains(android.getString("certificate_hash").replace(":","").toLowerCase(java.util.Locale.ROOT));
                }
            }
            if(web==null||!signed)throw new IllegalArgumentException("Google istemci/sertifika eşleşmiyor");
            found=new OwnerConfig(key,web,app);
        }
        if(found==null)throw new IllegalArgumentException("Panel SDK kaydı eksik");
        return found;
    }
}
