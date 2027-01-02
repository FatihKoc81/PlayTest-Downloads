package com.fatihkoc.playpanel;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
final class Vault {
 private final SharedPreferences prefs;private final String ALIAS;
 Vault(Context c){this(c,false);}
 Vault(Context c,boolean reviewOnly){ALIAS=reviewOnly?"fk_panel_review_snapshot_v1":"fk_play_panel_snapshot_v1";prefs=c.getSharedPreferences(reviewOnly?"review_panel_vault":"owner_panel_vault",Context.MODE_PRIVATE);}
 private SecretKey key()throws Exception{KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);if(s.containsAlias(ALIAS))return (SecretKey)s.getKey(ALIAS,null);KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());return g.generateKey();}
 void save(Snapshot snapshot)throws Exception{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());byte[] bytes=c.doFinal(snapshot.raw.toString().getBytes(StandardCharsets.UTF_8));if(!prefs.edit().putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).putString("sealed",Base64.encodeToString(bytes,Base64.NO_WRAP)).commit())throw new IllegalStateException("Save failed");}
 Snapshot load()throws Exception{String s=prefs.getString("sealed","");if(s.isEmpty())return null;Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(prefs.getString("iv",""),Base64.NO_WRAP)));return Snapshot.parse(new String(c.doFinal(Base64.decode(s,Base64.NO_WRAP)),StandardCharsets.UTF_8));}
 void clear()throws Exception{if(!prefs.edit().clear().commit())throw new IllegalStateException("Clear failed");KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);if(s.containsAlias(ALIAS))s.deleteEntry(ALIAS);}
}
