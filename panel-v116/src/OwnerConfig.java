package com.fatihkoc.playpanel.owner;

import org.json.JSONArray;
import org.json.JSONObject;

/** Accept only the genuine isolated owner application's ordinary SDK configuration. */
public final class OwnerConfig {
    public static final String APP="1:788632413048:android:3549c902ab463c2594de8d";
    public static final String PROJECT="fk-play-panel-metrics";
    public static final String NUMBER="788632413048";
    public static final String PACKAGE="com.fatihkoc.playpanel.testbuild";
    public static final String HOST="fk-play-panel-metrics-default-rtdb.europe-west1.firebasedatabase.app";
    public static final String DB="https://"+HOST;
    private static final String CERT="af6d3ebf0cc433e125728f79f3994acae12d6d59";
    public final String apiKey, webClient;
    private OwnerConfig(String key,String client) {apiKey=key;webClient=client;}
    public static OwnerConfig parse(String raw) throws Exception {
        if(raw==null || raw.length()>131072) throw new IllegalArgumentException("SDK yapılandırması eksik");
        JSONObject root=new JSONObject(raw);
        if(root.has("private_key")||root.has("client_secret")||root.has("type")) throw new IllegalArgumentException("Yönetici dosyası kabul edilmez");
        JSONObject info=root.getJSONObject("project_info");
        if(!PROJECT.equals(info.getString("project_id"))||!NUMBER.equals(info.getString("project_number"))||!DB.equals(info.getString("firebase_url"))) throw new IllegalArgumentException("Proje eşleşmiyor");
        JSONArray clients=root.getJSONArray("client");
        OwnerConfig found=null;
        for(int i=0;i<clients.length();i++){
            JSONObject c=clients.getJSONObject(i), ci=c.getJSONObject("client_info");
            if(!PACKAGE.equals(ci.getJSONObject("android_client_info").getString("package_name"))) continue;
            if(!APP.equals(ci.getString("mobilesdk_app_id"))||found!=null) throw new IllegalArgumentException("SDK uygulaması eşleşmiyor");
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
                    signed |= PACKAGE.equals(android.getString("package_name")) && CERT.equalsIgnoreCase(android.getString("certificate_hash").replace(":",""));
                }
            }
            if(web==null||!signed)throw new IllegalArgumentException("Google istemci/sertifika eşleşmiyor");
            found=new OwnerConfig(key,web);
        }
        if(found==null)throw new IllegalArgumentException("Panel SDK kaydı eksik");
        return found;
    }
}
