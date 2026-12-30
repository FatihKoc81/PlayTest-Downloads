package com.fatihkoc.playpanel;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.time.OffsetDateTime;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;

/** Owner-only connector. Stores endpoint and its scoped key separately from cached statistics. */
final class LivePanel {
    private static final String ALIAS="fk_play_panel_connection_v1", PREFS="owner_panel_connection";
    private static final int MAX_BYTES=65536;
    private final SharedPreferences prefs;
    private long generation;
    LivePanel(Context c){prefs=c.getApplicationContext().getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
    static final class Result {
        final boolean ok;
        final Snapshot snapshot;
        final String status;
        final int freshMetrics;
        private Result(boolean ok,Snapshot snapshot,String status,int freshMetrics){
            this.ok=ok;this.snapshot=snapshot;this.status=status;this.freshMetrics=freshMetrics;
        }
    }
    private static Result failure(String status){return new Result(false,null,status,0);}
    static URI validateUrl(String value) throws Exception {
        if(value==null || value.length()>400)throw new IllegalArgumentException("HTTPS adresi gerekli");
        URI u=new URI(value.trim());
        String host=u.getHost();
        if(!"https".equalsIgnoreCase(u.getScheme()) || host==null || host.length()>253 ||
           !host.matches("[A-Za-z0-9.-]+") || !host.contains(".") || host.matches("[0-9.]+") ||
           host.startsWith(".") || host.endsWith(".") || host.contains("..") ||
           host.equalsIgnoreCase("localhost") || host.toLowerCase(Locale.ROOT).endsWith(".localhost") ||
           host.toLowerCase(Locale.ROOT).endsWith(".local") ||
           u.getUserInfo()!=null || u.getRawQuery()!=null || u.getRawFragment()!=null ||
           (u.getPort()!=-1 && u.getPort()!=443) || !"/v1/snapshot".equals(u.getRawPath()))
            throw new IllegalArgumentException("Yalnız güvenli HTTPS /v1/snapshot adresi kullanılabilir");
        return u;
    }
    private static String validateBearer(String value){
        String b=value==null?"":value.trim();
        if(!b.matches("[A-Za-z0-9_-]{43,128}"))
            throw new IllegalArgumentException("Panele ait erişim anahtarı geçersiz");
        return b;
    }
    private SecretKey key(boolean create)throws Exception{
        KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);
        if(s.containsAlias(ALIAS))return (SecretKey)s.getKey(ALIAS,null);
        if(!create)throw new IllegalStateException("Missing key");
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build());
        return g.generateKey();
    }
    private static final class Configuration{
        final URI endpoint; final String token;
        Configuration(URI e,String t){endpoint=e;token=t;}
    }
    private synchronized Configuration readConfiguration()throws Exception{
        String sealed=prefs.getString("sealed",null),iv=prefs.getString("iv",null);
        if(sealed==null||iv==null)return null;
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
        JSONObject o=new JSONObject(new String(c.doFinal(Base64.decode(sealed,Base64.NO_WRAP)),StandardCharsets.UTF_8));
        return new Configuration(validateUrl(o.getString("url")),validateBearer(o.getString("bearer")));
    }
    synchronized boolean configured(){try{return readConfiguration()!=null;}catch(Exception e){return false;}}
    synchronized String endpoint(){try{Configuration c=readConfiguration();return c==null?null:c.endpoint.toASCIIString();}catch(Exception e){return null;}}
    synchronized void configure(String httpsSnapshotUrl,String bearer)throws Exception{
        URI uri=validateUrl(httpsSnapshotUrl);
        String token=validateBearer(bearer);
        JSONObject o=new JSONObject();o.put("url",uri.toASCIIString());o.put("bearer",token);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));
        byte[] enc=c.doFinal(o.toString().getBytes(StandardCharsets.UTF_8));
        if(!prefs.edit().putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP))
             .putString("sealed",Base64.encodeToString(enc,Base64.NO_WRAP)).commit())
            throw new IOException("Bağlantı saklanamadı");
        generation++;
    }
    synchronized void disconnect()throws Exception{
        generation++;
        if(!prefs.edit().clear().commit())throw new IOException("Bağlantı silinemedi");
        KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);if(s.containsAlias(ALIAS))s.deleteEntry(ALIAS);
    }
    // Network fetch never logs secrets, follows redirects, uploads owner data, or runs on the main thread.
    Result fetch(Snapshot current){
        HttpsURLConnection conn=null;
        Configuration cfg; long started;
        try {
            synchronized(this){cfg=readConfiguration();started=generation;}
            if(cfg==null)return failure("Sunucu bağlantısı kurulmadı");
            long deadline=System.nanoTime()+20_000_000_000L;
            conn=(HttpsURLConnection)cfg.endpoint.toURL().openConnection();
            conn.setConnectTimeout(8000);conn.setReadTimeout(12000);
            conn.setInstanceFollowRedirects(false);conn.setUseCaches(false);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization","Bearer "+cfg.token);
            conn.setRequestProperty("Accept","application/json");
            conn.setRequestProperty("Cache-Control","no-store");
            int status=conn.getResponseCode();
            if(status==401||status==403)return failure("Sunucu erişim anahtarı reddedildi");
            if(status==429)return failure("Yenileme sınırı doldu, daha sonra deneyin");
            if(status!=200)return failure("Sunucu verisi alınamadı (HTTP "+status+")");
            String ct=conn.getContentType();
            if(ct==null||!ct.split(";",2)[0].trim().equalsIgnoreCase("application/json"))
                return failure("Sunucu geçerli JSON verisi göndermedi");
            String cache=conn.getHeaderField("Cache-Control");
            if(cache==null||!Arrays.asList(cache.toLowerCase(Locale.ROOT).replace(" ","").split(",")).contains("no-store"))
                return failure("Sunucu gizlilik doğrulaması eksik");
            if(conn.getContentLengthLong()>MAX_BYTES)return failure("Sunucu verisi fazla büyük");
            byte[] body;
            try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[4096];int n;
                while((n=in.read(b))!=-1){if(System.nanoTime()>deadline)return failure("Sunucu yanıt süresini aştı");if(out.size()+n>MAX_BYTES)return failure("Sunucu verisi fazla büyük");out.write(b,0,n);}
                body=out.toByteArray();
            }
            Snapshot remote=Snapshot.parse(new String(body,StandardCharsets.UTF_8));
            if(remote.fixture)return failure("Test verisi canlı veri olarak kabul edilmedi");
            Result r=merge(current,remote,OffsetDateTime.now());
            synchronized(this){if(started!=generation)return failure("Bağlantı değiştirildi");}
            return r;
        }catch(javax.net.ssl.SSLException e){return failure("Güvenli HTTPS bağlantısı doğrulanamadı");}
         catch(java.net.SocketTimeoutException e){return failure("Sunucu yanıt süresini aştı");}
         catch(java.io.IOException e){return failure("Sunucuya ulaşılamadı");}
         catch(Exception e){return failure("Sunucu verisi veya bağlantı ayarı doğrulanamadı");}
        finally{if(conn!=null)conn.disconnect();}
    }
    // Maintain metric provenance: only replace each dated historical metric with a newer compatible
    // owner metric. An omitted live measurement is unknown immediately; do not keep it as live.
    static Result merge(Snapshot current,Snapshot remote,OffsetDateTime now)throws Exception{
        if(remote==null||remote.fixture)throw new IllegalArgumentException("Owner source required");
        if(remote.captured.isAfter(now.plusMinutes(2)))throw new IllegalArgumentException("Future source");
        if(current!=null && current.fixture)current=null;
        JSONObject o=new JSONObject();
        o.put("schema",1);o.put("mode","owner");
        OffsetDateTime captured=remote.captured;
        if(current!=null&&current.captured.isAfter(captured))captured=current.captured;
        o.put("capturedAt",captured.toString());
        // Never change verified console IDs as side effect of installing a server.
        String oldDev=current==null?"":current.raw.optString("consoleDeveloperId","");
        String newDev=remote.raw.optString("consoleDeveloperId","");
        if(!oldDev.isEmpty()&&!newDev.isEmpty()&&!oldDev.equals(newDev))
            throw new IllegalArgumentException("Developer changed");
        String dev=oldDev.isEmpty()?newDev:oldDev;if(!dev.isEmpty())o.put("consoleDeveloperId",dev);
        JSONArray rows=new JSONArray();int fresh=0,received=0;
        for(String p:Snapshot.PACKAGES){
            JSONObject a=new JSONObject(),ms=new JSONObject();
            a.put("package",p);a.put("metrics",ms);
            String oldId=appId(current,p),newId=appId(remote,p);
            if(!oldId.isEmpty()&&!newId.isEmpty()&&!oldId.equals(newId))throw new IllegalArgumentException("App ID changed");
            String id=oldId.isEmpty()?newId:oldId;if(!dev.isEmpty()&&!id.isEmpty())a.put("consoleAppId",id);
            for(String k:Snapshot.METRICS){
                JSONObject n=remote.metric(p,k),old=current==null?null:current.metric(p,k);
                if("connected".equals(k)||"recent30".equals(k)||"todayUnique".equals(k)){
                    if(n!=null){
                        OffsetDateTime observed=OffsetDateTime.parse(n.getString("asOf"));
                        // 30-min activeUsers report is separate; result freshness threshold is 2 min.
                        if(!observed.isBefore(now.minusMinutes(2))&&!observed.isAfter(now.plusMinutes(1))&&
                              (!"todayUnique".equals(k)||n.getString("date").equals(now.atZoneSameInstant(java.time.ZoneId.of("Europe/Istanbul")).toLocalDate().toString()))){
                            ms.put(k,n);fresh++;received++;
                        }
                    }
                }else{
                    JSONObject preferred=old;
                    if(n!=null){
                        received++;
                        // GA4 DAU and Play DAU are distinct. Keep official Play DAU if available.
                        if(preferred==null || (!"ga4_core".equals(n.getString("source")) &&
                             "ga4_core".equals(preferred.getString("source"))) ||
                           (n.getString("source").equals(preferred.getString("source")) &&
                             !older(n,preferred)))preferred=n;
                    }
                    if(preferred!=null)ms.put(k,preferred);
                }
            }
            rows.put(a);
        }
        o.put("apps",rows);
        Snapshot merged=Snapshot.parse(o.toString());
        return new Result(true,merged,fresh>0?"Sunucu bağlı · canlı kaynak ölçümü alındı":
                (received>0?"Sunucu bağlı · anlık ölçüm bulunmuyor":"Sunucu bağlı · yeni ölçüm bulunmuyor"),fresh);
    }
    private static String appId(Snapshot s,String p){
        if(s==null)return "";JSONArray a=s.raw.optJSONArray("apps");
        for(int i=0;i<a.length();i++){JSONObject r=a.optJSONObject(i);if(p.equals(r.optString("package")))return r.optString("consoleAppId","");}
        return "";
    }
    private static boolean older(JSONObject n,JSONObject old)throws Exception{
        if(n.has("date")&&old.has("date")){
            int date=n.getString("date").compareTo(old.getString("date"));
            if(date!=0)return date<0;
        }
        return OffsetDateTime.parse(n.getString("asOf")).isBefore(OffsetDateTime.parse(old.getString("asOf")));
    }
}

