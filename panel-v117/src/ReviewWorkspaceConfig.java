package com.fatihkoc.playpanel.owner;

import android.content.Context;
import org.json.JSONObject;

/** Genuine developer-provided, signed-bundle FirebaseOptions of the separate empty review project. */
public final class ReviewWorkspaceConfig {
    public static final String PROJECT="fk-panel-review";
    public static final String NUMBER="152762635544";
    public static final String APP="1:152762635544:android:766289034306bf59107a6d";
    public static final String DB="https://fk-panel-review-default-rtdb.europe-west1.firebasedatabase.app";
    public final String apiKey;
    private ReviewWorkspaceConfig(String key){apiKey=key;}
    public static ReviewWorkspaceConfig parse(String raw,Context context)throws Exception{
        if(raw==null||raw.length()>131072||!OwnerConfig.PACKAGE.equals(context.getPackageName()))throw new SecurityException();
        JSONObject o=new JSONObject(raw);
        OwnerConfig.onlyStringFields(o,"format","projectId","projectNumber","appId","packageName","databaseUrl","apiKey");
        if(!"fk-panel-review-options-v1".equals(o.getString("format"))||!PROJECT.equals(o.getString("projectId"))||
            !NUMBER.equals(o.getString("projectNumber"))||!APP.equals(o.getString("appId"))||
            !OwnerConfig.PACKAGE.equals(o.getString("packageName"))||!DB.equals(o.getString("databaseUrl"))||
            PROJECT.equals(OwnerConfig.PROJECT)||PROJECT.equals(ProductionOwnerConfig.PROJECT)||
            DB.equals(OwnerConfig.DB)||DB.equals(ProductionOwnerConfig.DB))throw new SecurityException("İnceleme projesi eşleşmiyor");
        String key=o.getString("apiKey");
        if(!key.matches("AIza[A-Za-z0-9_-]{30,60}"))throw new SecurityException("İnceleme SDK anahtarı geçersiz");
        return new ReviewWorkspaceConfig(key);
    }
}
