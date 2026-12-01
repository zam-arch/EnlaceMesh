package com.zg.enlacemesh;
import android.content.*;
import android.security.keystore.*;
import java.security.*;
import java.security.spec.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.util.*;

final class LocalMeshStore {
    final SharedPreferences prefs; final KeyPair identity; final Mesh.Queue queue=new Mesh.Queue();
    final LinkedHashMap<String,PublicKey> contacts=new LinkedHashMap<>();
    LocalMeshStore(Context c) throws Exception {
        prefs=c.getSharedPreferences("mesh_v2",Context.MODE_PRIVATE);KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        String alias="enlace_identity_v2";String saved=prefs.getString("private",null);
        if(!ks.containsAlias(alias)){if(saved!=null)throw new GeneralSecurityException("Clave local perdida");KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());gen.generateKey();}
        SecretKey k=(SecretKey)ks.getKey(alias,null);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        if(saved==null){identity=Mesh.identity();cipher.init(Cipher.ENCRYPT_MODE,k);byte[] encrypted=cipher.doFinal(identity.getPrivate().getEncoded());if(!prefs.edit().putString("private",Mesh.B64.encodeToString(encrypted)).putString("iv",Mesh.B64.encodeToString(cipher.getIV())).putString("public",Mesh.code(identity.getPublic())).commit())throw new IllegalStateException("No se guardó la identidad");}
        else{cipher.init(Cipher.DECRYPT_MODE,k,new GCMParameterSpec(128,Mesh.DEC.decode(prefs.getString("iv",""))));PrivateKey p=KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(cipher.doFinal(Mesh.DEC.decode(saved))));identity=new KeyPair(Mesh.contact(prefs.getString("public","")),p);}
        for(String line:prefs.getString("contacts","").split("\n")){try{PublicKey p=Mesh.contact(line);contacts.put(Mesh.code(p),p);}catch(Exception ignored){}}
        for(String line:prefs.getString("packets","").split("\n")){try{queue.add(Mesh.parse(Mesh.DEC.decode(line)),System.currentTimeMillis());}catch(Exception ignored){}}
    }
    boolean addContact(PublicKey p){String code=Mesh.code(p);if(code.equals(Mesh.code(identity.getPublic())))return false;if(contacts.containsKey(code))return true;if(contacts.size()>=128)return false;contacts.put(code,p);if(prefs.edit().putString("contacts",String.join("\n",contacts.keySet())).commit())return true;contacts.remove(code);return false;}
    boolean save(){StringBuilder out=new StringBuilder();for(Mesh.Packet p:queue.entries.values())out.append(Mesh.B64.encodeToString(p.raw)).append('\n');return prefs.edit().putString("packets",out.toString()).commit();}
    boolean add(Mesh.Packet p){if(!queue.add(p,System.currentTimeMillis()))return false;if(save())return true;queue.entries.remove(p.uid);return false;}
}
