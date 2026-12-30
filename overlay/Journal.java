package com.fatihkoc.testersqajournal;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.time.LocalDate;
final class Journal {
 private final SharedPreferences prefs;private final String journalKey;
 Journal(Context c){this(c,null);}
 Journal(Context c,String packageName){prefs=c.getSharedPreferences("private_qa_journal",Context.MODE_PRIVATE);if(packageName!=null&&!java.util.Arrays.asList(AppDirectory.PACKAGES).contains(packageName))throw new IllegalArgumentException("Unknown app");journalKey=packageName==null?"journal":"journal_"+packageName;}
 boolean hasJournal(){return prefs.contains(journalKey);}
 boolean admitted(){return prefs.getBoolean("adult",false);}
 boolean languageChosen(){return prefs.contains("language");}
 String language(){String v=prefs.getString("language","tr");return AppLanguage.valid(v)?v:"tr";}
 void setLanguage(String language){if(!AppLanguage.valid(language))throw new IllegalArgumentException("Invalid language");prefs.edit().putString("language",language).apply();}
 void clearJournal(){prefs.edit().remove(journalKey).apply();}
 void admit(){prefs.edit().putBoolean("adult",true).apply();}
 JSONObject load(){try{return new JSONObject(prefs.getString(journalKey,fresh(LocalDate.now()).toString()));}catch(JSONException e){throw new IllegalStateException("Local journal could not be read.",e);}}
 static JSONObject fresh(LocalDate t){try{JSONObject o=new JSONObject();o.put("title","My QA journal");o.put("start",t.toString());o.put("checks",new JSONObject());o.put("defects",new JSONArray());o.put("observations",new JSONObject());return o;}catch(JSONException e){throw new IllegalStateException(e);}}
 void save(JSONObject o){prefs.edit().putString(journalKey,o.toString()).apply();}
 void clear(){prefs.edit().clear().apply();}
 static JSONObject checks(JSONObject j){return j.optJSONObject("checks");}
 static JSONArray defects(JSONObject j){return j.optJSONArray("defects");}
 static JSONObject observations(JSONObject j){return j.optJSONObject("observations");}
 static String check(JSONObject j,int n){return checks(j).optString(String.valueOf(n),"Not tested");}
 static void markCheck(JSONObject j,int n,String state)throws JSONException{if(n<0||n>=JournalRules.CHECKS.length||!JournalRules.validCheck(state))throw new IllegalArgumentException("Invalid checklist item");checks(j).put(String.valueOf(n),state);}
 static void defect(JSONObject j,String title,String severity,String steps,String expected,String actual,LocalDate date)throws JSONException{
  if(!JournalRules.validSeverity(severity)||!JournalRules.completeDefect(title,steps,expected,actual))throw new IllegalArgumentException("Complete all defect fields");
  JSONArray a=defects(j);if(a.length()>=200)throw new IllegalArgumentException("Journal limit: 200 defects");
  JSONObject d=new JSONObject();d.put("title",title.trim());d.put("severity",severity);d.put("steps",steps.trim());d.put("expected",expected.trim());d.put("actual",actual.trim());d.put("date",date.toString());d.put("resolved",false);a.put(d);
 }
 static void resolve(JSONObject j,int n,boolean done)throws JSONException{defects(j).getJSONObject(n).put("resolved",done);}
 static void observe(JSONObject j,int day,String state,String note,LocalDate now)throws JSONException{
  if(!JournalRules.canObserve(LocalDate.parse(j.getString("start")),now,day)||!JournalRules.validObservation(state)||note.trim().isEmpty())throw new IllegalArgumentException("Record an actual eligible day with a note.");
  JSONObject d=new JSONObject();d.put("state",state);d.put("note",note.trim());d.put("date",now.toString());observations(j).put(String.valueOf(day),d);
 }
 static int checked(JSONObject j){int x=0;for(int i=0;i<JournalRules.CHECKS.length;i++)if(!"Not tested".equals(check(j,i)))x++;return x;}
 static int open(JSONObject j){int x=0;JSONArray a=defects(j);for(int i=0;i<a.length();i++)if(!a.optJSONObject(i).optBoolean("resolved"))x++;return x;}
 static String summary(JSONObject j){return summary(j,false);}
 static String summary(JSONObject j,boolean tr){return LocaleText.summary(checked(j),open(j),observations(j).length(),tr);}
 static String report(JSONObject j){return report(j,false);}
 static String report(JSONObject j,boolean tr){
  String title=j.optString("title");if(!j.optBoolean("titleCustom")&&"My QA journal".equals(title))title=LocaleText.t(title,tr);
  StringBuilder b=new StringBuilder("Test Pro+ — ").append(LocaleText.t("Individual manual observations",tr)).append("\n").append(LocaleText.t("This report is NOT Google Play registrations, verified tester participation, a test exchange, or approval evidence.",tr)).append("\n").append(LocaleText.t("Project",tr)).append(": ").append(title).append("\n").append(j.has("appPackage")?LocaleText.t("App package",tr)+": "+j.optString("appPackage")+"\n":"").append(summary(j,tr)).append("\n\n").append(LocaleText.t("Checklist",tr).toUpperCase(tr?java.util.Locale.forLanguageTag("tr-TR"):java.util.Locale.US)).append("\n");
  for(int i=0;i<JournalRules.CHECKS.length;i++)b.append(LocaleText.t(JournalRules.CHECKS[i],tr)).append(": ").append(LocaleText.t(check(j,i),tr)).append("\n");
  b.append("\n").append(LocaleText.t("Defects",tr).toUpperCase(tr?java.util.Locale.forLanguageTag("tr-TR"):java.util.Locale.US)).append("\n");JSONArray a=defects(j);
  for(int i=0;i<a.length();i++){JSONObject d=a.optJSONObject(i);b.append(d.optString("title")).append(" | ").append(LocaleText.t(d.optString("severity"),tr)).append(" | ").append(LocaleText.t(d.optBoolean("resolved")?"Resolved":"Open",tr)).append(" | ").append(LocaleText.date(d.optString("date"),tr)).append("\n").append(LocaleText.t("Steps",tr)).append(": ").append(d.optString("steps")).append("\n").append(LocaleText.t("Expected",tr)).append(": ").append(d.optString("expected")).append("\n").append(LocaleText.t("Actual",tr)).append(": ").append(d.optString("actual")).append("\n\n");}
  b.append(LocaleText.t("14-day observation window (individual)",tr).toUpperCase(tr?java.util.Locale.forLanguageTag("tr-TR"):java.util.Locale.US)).append("\n");
  for(int i=1;i<=JournalRules.DAYS;i++){JSONObject d=observations(j).optJSONObject(String.valueOf(i));b.append(LocaleText.day(i,tr)).append(": ");if(d==null)b.append(LocaleText.t("No observation",tr));else b.append(LocaleText.t(d.optString("state"),tr)).append(" (").append(LocaleText.t("logged",tr)).append(" ").append(LocaleText.date(d.optString("date"),tr)).append(") — ").append(d.optString("note"));b.append("\n");}return b.toString();
 }
}

