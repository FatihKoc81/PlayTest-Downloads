package com.fatihkoc.playpanel.owner;
import org.json.*;
/** Only exact SDK client registration in isolated production metrics; no administrator credentials accepted. */
public final class ProductionOwnerConfig {
 public static final String PROJECT="fk-play-production-metrics", NUMBER="233685157996", APP="1:233685157996:android:5abe391c21cb9d59683049", DB="https://fk-play-production-metrics-default-rtdb.europe-west1.firebasedatabase.app";
 public final String apiKey,webClient,appId;
 private ProductionOwnerConfig(String a,String w,String p){apiKey=a;webClient=w;appId=p;}
 public static ProductionOwnerConfig parse(String raw,OwnerConfig qa)throws Exception{
  if(raw==null||qa==null||raw.length()>131072)throw new IllegalArgumentException();
  JSONObject j=new JSONObject(raw);
  if(j.has("private_key")||j.has("client_secret")||j.has("type"))throw new SecurityException();
  JSONObject i=j.getJSONObject("project_info");
  if(!PROJECT.equals(i.getString("project_id"))||!NUMBER.equals(i.getString("project_number"))||!DB.equals(i.getString("firebase_url")))throw new SecurityException();
  if(!qa.webClient.startsWith("788632413048-")||!qa.webClient.endsWith(".apps.googleusercontent.com"))throw new SecurityException();
  JSONArray all=j.getJSONArray("client");ProductionOwnerConfig result=null;
  for(int n=0;n<all.length();n++){JSONObject c=all.getJSONObject(n),ci=c.getJSONObject("client_info");
   if(!OwnerConfig.PACKAGE.equals(ci.getJSONObject("android_client_info").getString("package_name")))continue;
   String app=ci.getString("mobilesdk_app_id");
   if(result!=null||!APP.equals(app))throw new SecurityException();
   JSONArray keys=c.getJSONArray("api_key");if(keys.length()!=1)throw new SecurityException();
   String key=keys.getJSONObject(0).getString("current_key");
   if(!key.matches("AIza[A-Za-z0-9_-]{30,60}")||key.equals(qa.apiKey))throw new SecurityException();
   // The exact existing QA web OAuth client is officially safelisted in production.
   // No new Android OAuth pair is used because it would conflict with QA.
   result=new ProductionOwnerConfig(key,qa.webClient,app);
  }
  if(result==null)throw new SecurityException();return result;
 }

 /** Accept only explicit, genuine project/app options packaged by the developer.
  * The actual QA web client is intentionally shared as authorized in the existing
  * production provider; no Android OAuth IDs are inferred or synthesized. */
 public static ProductionOwnerConfig parseManual(String raw,OwnerConfig qa)throws Exception{
  if(raw==null||qa==null||raw.length()>131072)throw new SecurityException();
  JSONObject root=new JSONObject(raw);
  OwnerConfig.onlyStringFields(root,"format","projectId","projectNumber","appId","packageName","databaseUrl","apiKey");
  if(!OwnerConfig.MANUAL_FORMAT.equals(root.getString("format"))||!PROJECT.equals(root.getString("projectId"))||
      !NUMBER.equals(root.getString("projectNumber"))||!APP.equals(root.getString("appId"))||
      !OwnerConfig.PACKAGE.equals(root.getString("packageName"))||!DB.equals(root.getString("databaseUrl")))throw new SecurityException("Gerçek Play seçenekleri eşleşmiyor");
  String key=root.getString("apiKey");
  if(!key.matches("AIza[A-Za-z0-9_-]{30,60}")||key.equals(qa.apiKey)||
      !qa.webClient.matches(OwnerConfig.NUMBER+"-[A-Za-z0-9.-]+[.]apps[.]googleusercontent[.]com"))throw new SecurityException("Firebase istemci seçenekleri geçersiz");
  return new ProductionOwnerConfig(key,qa.webClient,APP);
 }
}
