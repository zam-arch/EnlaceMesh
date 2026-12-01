package com.zg.enlacemesh;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.PublicKey;

/** Opt-in, manually shared contact card. Never included in a BLE advertisement. */
final class ProfileCard {
    static final String HEADER="ENLACE-MESH/1";
    static final int NAME_MAX=40, ABOUT_MAX=120;
    final PublicKey key;
    final String name;
    ProfileCard(PublicKey key,String name){this.key=key;this.name=name;}
    static String clean(String raw,int max){
        if(raw==null)throw new IllegalArgumentException("Texto inválido");
        for(int i=0;i<raw.length();){int c=raw.codePointAt(i);i+=Character.charCount(c);int type=Character.getType(c);
            if(Character.isISOControl(c)||type==Character.SURROGATE||type==Character.LINE_SEPARATOR||type==Character.PARAGRAPH_SEPARATOR||(type==Character.FORMAT&&c!=0x200c&&c!=0x200d))throw new IllegalArgumentException("Usa texto de una sola línea");}
        String value=raw.trim();if(value.codePointCount(0,value.length())>max)throw new IllegalArgumentException("Máximo "+max+" caracteres");return value;
    }
    static String initial(String value){return value.isEmpty()?"?":new String(Character.toChars(value.codePointAt(0))).toUpperCase(java.util.Locale.ROOT);}
    static String encode(PublicKey key,String name){String clean=clean(name,NAME_MAX);return clean.isEmpty()?Mesh.code(key):HEADER+"\n"+Mesh.code(key)+"\n"+Mesh.B64.encodeToString(clean.getBytes(StandardCharsets.UTF_8));}
    static ProfileCard parse(String raw)throws Exception{
        if(raw==null||raw.length()>1024)throw new IllegalArgumentException("Código inválido");
        String[] lines=raw.trim().split("\\r?\\n",-1);
        if(lines.length==1)return new ProfileCard(Mesh.contact(lines[0]),"");
        if(lines.length!=3||!HEADER.equals(lines[0]))throw new IllegalArgumentException("Tarjeta inválida");
        PublicKey key=Mesh.contact(lines[1]);byte[] bytes=Mesh.DEC.decode(lines[2]);
        String name=clean(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString(),NAME_MAX);
        if(name.isEmpty()||!Mesh.B64.encodeToString(name.getBytes(StandardCharsets.UTF_8)).equals(lines[2]))throw new IllegalArgumentException("Nombre inválido");
        return new ProfileCard(key,name);
    }
}
