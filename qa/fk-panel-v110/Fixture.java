package com.example.fkpanelfixture;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.database.Cursor;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import org.json.*;
public final class Fixture extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);try{
 String mode=getIntent().getStringExtra("mode");
 JSONObject root;
 if("invalid".equals(mode))root=new JSONObject().put("schema",999);
 else{String t=OffsetDateTime.now().toString(),d=LocalDate.now().toString();JSONObject arena=new JSONObject().put("connected",metric(42,t,null)).put("dau",metric(0,t,d)).put("audience",metric(3,t,null)).put("firstTimeUsers",metric(7,t,null)).put("closedEnrolled",metric(2,t,null));JSONObject derby=new JSONObject().put("dad",metric(4,t,d));root=new JSONObject().put("schema",1).put("mode","fixture").put("capturedAt",t).put("apps",new JSONArray().put(new JSONObject().put("package","com.fatihkoc.arena.mobile").put("metrics",arena)).put(new JSONObject().put("package","com.derbi.mobile").put("metrics",derby)));}
 try(OutputStream o=new FileOutputStream(new File(getFilesDir(),"fixture.json"))){o.write(root.toString().getBytes(StandardCharsets.UTF_8));}
 Uri u=Uri.parse("content://com.example.fkpanelfixture.report/fixture.json");Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(u,"application/json");i.setPackage("com.fatihkoc.playpanel.testbuild");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);i.setClipData(ClipData.newRawUri("Synthetic fixture",u));startActivity(i);finish();
 }catch(Exception e){throw new RuntimeException(e);}}
 private JSONObject metric(int value,String t,String date)throws Exception{JSONObject o=new JSONObject().put("value",value).put("source","fixture").put("asOf",t);if(date!=null)o.put("date",date);return o;}
 public static final class Provider extends ContentProvider{
  public boolean onCreate(){return true;}
  @Override public String getType(Uri u){return "application/json";}
  @Override public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if(!"r".equals(mode)||!"/fixture.json".equals(u.getPath()))throw new FileNotFoundException();return ParcelFileDescriptor.open(new File(getContext().getFilesDir(),"fixture.json"),ParcelFileDescriptor.MODE_READ_ONLY);}
  public Cursor query(Uri uri,String[] p,String s,String[] a,String o){return null;}
  public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
  public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
  public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 }
}
