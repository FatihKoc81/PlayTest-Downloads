package com.fatihkoc.playpanel.owner;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

/** Accept only the genuine isolated owner application's ordinary SDK configuration. */
public final class OwnerConfig {
    public static final String APP="1:788632413048:android:c45383cf681c327694de8d";
    private static final String REGISTERED_UPLOAD_CERT="8c5d1603fd5b29a762380d7de0ab57cb4fc9fccb";
    public static final String PROJECT="fk-play-panel-metrics";
    public static final String NUMBER="788632413048";
    public static final String PACKAGE="com.fatihkoc.fkpanel";
    public static final String HOST="fk-play-panel-metrics-default-rtdb.europe-west1.firebasedatabase.app";
    public static final String DB="https://"+HOST;
    public final String apiKey, webClient, appId;
    private OwnerConfig(String key,String client,String app) {apiKey=key;webClient=client;appId=app;}
    public static OwnerConfig parse(String raw,Context context) throws Exception {
        if(raw==null || raw.length()>131072) throw new IllegalArgumentException("SDK yapılandırması eksik");
        JSONObject root=new JSONObject(raw);
        if(root.has("private_key")||root.has("client_secret")||root.has("type")) throw new IllegalArgumentException("Yönetici dosyası kabul edilmez");
        JSONObject info=root.getJSONObject("project_info");
        if(!PROJECT.equals(info.getString("project_id"))||!NUMBER.equals(info.getString("project_number"))||!DB.equals(info.getString("firebase_url"))) throw new IllegalArgumentException("Proje eşleşmiyor");
        if(!PACKAGE.equals(context.getPackageName()))throw new SecurityException("Paket eşleşmiyor");
        // The SDK JSON is pinned to this registered app and upload OAuth client.
        // Google Play's separate app signing cert may be registered after the initial draft upload.
        // Credential Manager / Google OAuth validate the installed cert server-side; no live data
        // is available without verified Google provider identity and the existing ownerAccess gate.
        JSONArray clients=root.getJSONArray("client");
        OwnerConfig found=null;
        for(int i=0;i<clients.length();i++){
            JSONObject c=clients.getJSONObject(i), ci=c.getJSONObject("client_info");
            if(!PACKAGE.equals(ci.getJSONObject("android_client_info").getString("package_name"))) continue;
            String app=ci.getString("mobilesdk_app_id");
            if(!APP.equals(app)||found!=null) throw new IllegalArgumentException("SDK uygulaması eşleşmiyor");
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
                    signed |= PACKAGE.equals(android.getString("package_name")) && REGISTERED_UPLOAD_CERT.equalsIgnoreCase(android.getString("certificate_hash").replace(":",""));
                }
            }
            if(web==null||!signed)throw new IllegalArgumentException("Google istemci/sertifika eşleşmiyor");
            found=new OwnerConfig(key,web,app);
        }
        if(found==null)throw new IllegalArgumentException("Panel SDK kaydı eksik");
        return found;
    }

    static final String MANUAL_FORMAT="fk-panel-firebase-options-v1";
    /** Strict local developer-supplied FirebaseOptions, in a build asset only (not an
     * imported report or a fabricated Google Services config). OAuth registration and
     * app signature authorization remain Google's responsibility; the ownerAccess
     * Firebase server gate is unchanged. */
    static void onlyStringFields(JSONObject obj,String... fields)throws Exception {
        if(obj.length()!=fields.length)throw new SecurityException("Seçenek alanları eşleşmiyor");
        for(String field:fields)if(!(obj.get(field) instanceof String))throw new SecurityException("Seçenek alanı geçersiz");
    }
    public static OwnerConfig parseManual(String raw,Context context)throws Exception {
        if(raw==null||raw.length()>131072||!PACKAGE.equals(context.getPackageName()))throw new SecurityException();
        JSONObject root=new JSONObject(raw);
        onlyStringFields(root,"format","projectId","projectNumber","appId","packageName","databaseUrl","apiKey","googleWebClientId");
        if(!MANUAL_FORMAT.equals(root.getString("format"))||!PROJECT.equals(root.getString("projectId"))||
           !NUMBER.equals(root.getString("projectNumber"))||!APP.equals(root.getString("appId"))||
           !PACKAGE.equals(root.getString("packageName"))||!DB.equals(root.getString("databaseUrl")))throw new SecurityException("Gerçek panel seçenekleri eşleşmiyor");
        String key=root.getString("apiKey"), web=root.getString("googleWebClientId");
        if(!key.matches("AIza[A-Za-z0-9_-]{30,60}")||!web.matches(NUMBER+"-[A-Za-z0-9.-]+[.]apps[.]googleusercontent[.]com"))throw new SecurityException("Firebase istemci seçenekleri geçersiz");
        return new OwnerConfig(key,web,APP);
    }
}
