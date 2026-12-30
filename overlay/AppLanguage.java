package com.fatihkoc.testersqajournal;
import android.content.Context;
import java.util.*;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
/** Presentation locale only; QA and authentication state use canonical keys. */
final class AppLanguage {
 static final String[] CODES={"pt","it","fr","de","tr","en","es"};
 static final String[] NAMES={"Português","Italiano","Français","Deutsch","Türkçe","English","Español"};
 static String chosen="tr"; static JSONObject words=new JSONObject();
 static boolean valid(String code){return Arrays.asList(CODES).contains(code);}
 static int index(){int n=Arrays.asList(CODES).indexOf(chosen);return n<0?4:n;}
 static void select(Context c,String code){
  if(!valid(code))code="tr"; chosen=code;words=new JSONObject();
  if("tr".equals(code)||"en".equals(code))return;
  try(InputStream input=c.getAssets().open("languages/"+code+".json")){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=input.read(b))!=-1)out.write(b,0,n);words=new JSONObject(out.toString(StandardCharsets.UTF_8.name()));}catch(Exception ignored){}
 }
 static String translate(String english){return words.optString(english,english);}
 static String name(){return NAMES[index()];}
}