package com.fatihkoc.playpanel;
import org.json.*;
import java.time.*;
import java.util.*;
final class Snapshot {
 static final String[] PACKAGES={"com.fatihkoc.arena.mobile","com.derbi.mobile","com.fatihkoc.fspeed","com.fatihkoc.resetnight.godot3d","com.fatihkoc.akinci","com.fatihkoc.apexassistant","com.fatihkoc.ftvplayer","com.fatihkoc.testersqajournal"};
 static final String[] NAMES={"ARENA","DERBİ","F-SPEED","RESET NIGHT","World of Empires","APEX","F TV","Test Pro+"};
 static final String[] MARKS={"A","D","FS","RN","WE","AX","TV","TP"};
 static final String[] METRICS={"connected","recent30","todayUnique","dau","dauFinal","dad","audience","firstTimeUsers","closedEnrolled","cohortCount","cohortDays"};
 static final Map<String,String> SOURCES;
 static {Map<String,String> s=new HashMap<>();s.put("connected","app_server_concurrency");s.put("recent30","ga4_realtime");s.put("todayUnique","app_server_daily_unique");s.put("dau","play_statistics");s.put("dauFinal","play_statistics");s.put("dad","play_statistics");s.put("audience","play_statistics");s.put("firstTimeUsers","play_statistics");s.put("closedEnrolled","play_console_closed_test");s.put("cohortCount","play_console_closed_test");s.put("cohortDays","play_console_closed_test");SOURCES=Collections.unmodifiableMap(s);}
 final JSONObject raw;final boolean fixture;final OffsetDateTime captured;
 private Snapshot(JSONObject r)throws Exception{raw=r;fixture="fixture".equals(r.getString("mode"));captured=OffsetDateTime.parse(r.getString("capturedAt"));}
 static boolean known(String p){return Arrays.asList(PACKAGES).contains(p);}
 static String text(JSONObject o,String k,int max)throws Exception{Object x=o.get(k);if(!(x instanceof String)||((String)x).trim().isEmpty()||((String)x).length()>max)throw new IllegalArgumentException(k);return (String)x;}
 static void only(JSONObject o,String... allowed){Set<String> a=new HashSet<>(Arrays.asList(allowed));Iterator<String> keys=o.keys();while(keys.hasNext())if(!a.contains(keys.next()))throw new IllegalArgumentException("Unknown field");}
 static OffsetDateTime time(String s)throws Exception{OffsetDateTime t=OffsetDateTime.parse(s);if(t.isAfter(OffsetDateTime.now().plusMinutes(10)))throw new IllegalArgumentException("Future timestamp");return t;}
 static Snapshot parse(String json)throws Exception{
  if(json==null||json.length()>65536)throw new IllegalArgumentException("Snapshot too large");
  JSONObject o=new JSONObject(json);only(o,"schema","mode","capturedAt","apps","consoleDeveloperId");if(o.getInt("schema")!=1)throw new IllegalArgumentException("Schema");
  String mode=text(o,"mode",12);if(!mode.equals("owner")&&!mode.equals("fixture"))throw new IllegalArgumentException("Mode");boolean fixture=mode.equals("fixture");if(o.has("consoleDeveloperId")&&(fixture||!text(o,"consoleDeveloperId",24).matches("[0-9]{10,24}")))throw new IllegalArgumentException("Console developer ID");OffsetDateTime captured=time(text(o,"capturedAt",40));JSONArray rows=o.getJSONArray("apps");if(rows.length()>PACKAGES.length)throw new IllegalArgumentException("Too many records");
  Set<String> seen=new HashSet<>();for(int i=0;i<rows.length();i++){
   JSONObject a=rows.getJSONObject(i);only(a,"package","metrics","consoleAppId");if(a.has("consoleAppId")&&(fixture||!o.has("consoleDeveloperId")||!text(a,"consoleAppId",24).matches("[0-9]{10,24}")))throw new IllegalArgumentException("Console app ID");String p=text(a,"package",100);if(!known(p)||!seen.add(p))throw new IllegalArgumentException("Unknown/duplicate app");JSONObject ms=a.getJSONObject("metrics");Iterator<String> keys=ms.keys();
   while(keys.hasNext()){String k=keys.next();if(!SOURCES.containsKey(k))throw new IllegalArgumentException("Unknown metric");JSONObject m=ms.getJSONObject(k);only(m,"value","asOf","source","date","note");Object x=m.get("value");if(!(x instanceof Integer||x instanceof Long)||((Number)x).longValue()<0)throw new IllegalArgumentException("Invalid count");long n=((Number)x).longValue();if(k.equals("cohortDays")&&n>365||k.equals("cohortCount")&&n<12)throw new IllegalArgumentException("Invalid cohort");OffsetDateTime observed=time(text(m,"asOf",40));if(observed.isAfter(captured.plusMinutes(10)))throw new IllegalArgumentException("Observation newer than capture");
    String source=text(m,"source",40);if(fixture){if(!source.equals("fixture"))throw new IllegalArgumentException("Fixture source");}
    else{if(!SOURCES.get(k).equals(source)&&!(k.equals("dau")&&source.equals("ga4_core"))&&!(k.equals("firstTimeUsers")&&source.equals("play_gcs_statistics")))throw new IllegalArgumentException("Source/metric mismatch");}
    if((k.equals("dau")||k.equals("dauFinal")||k.equals("dad")||k.equals("todayUnique"))&&!m.has("date"))throw new IllegalArgumentException("Daily metric date required");
    if(m.has("date")){LocalDate d=LocalDate.parse(text(m,"date",12));if(k.equals("todayUnique")){if(!d.equals(observed.atZoneSameInstant(ZoneId.of("Europe/Istanbul")).toLocalDate()))throw new IllegalArgumentException("Today metric must match Istanbul observation day");}else if(d.isAfter(observed.toLocalDate()))throw new IllegalArgumentException("Future metric date");}
    if(m.has("note"))text(m,"note",240);
   }
  }return new Snapshot(o);
 }
 JSONObject metric(String p,String k){JSONArray a=raw.optJSONArray("apps");for(int i=0;i<a.length();i++){JSONObject r=a.optJSONObject(i);if(p.equals(r.optString("package")))return r.optJSONObject("metrics").optJSONObject(k);}return null;}
 String consoleUrl(String p){if(fixture||!raw.has("consoleDeveloperId"))return null;JSONArray a=raw.optJSONArray("apps");for(int i=0;i<a.length();i++){JSONObject r=a.optJSONObject(i);if(p.equals(r.optString("package"))&&r.has("consoleAppId"))return "https://play.google.com/console/u/0/developers/"+raw.optString("consoleDeveloperId")+"/app/"+r.optString("consoleAppId")+"/statistics";}return null;}
 int knownApps(){int n=0;for(String p:PACKAGES){for(String k:METRICS)if(metric(p,k)!=null){n++;break;}}return n;}
}
