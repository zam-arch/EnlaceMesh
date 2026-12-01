package com.zg.enlacemesh;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/** Experimental, bounded store-and-forward protocol. All packet fields except ciphertext are public. */
final class Mesh {
    static final int MAX_TEXT=512, MAX_PACKET=1024, MAX_QUEUE=160;
    static final long LIFE=48*60*60*1000L, SKEW=10*60*1000L;
    static final long PING_LIFE=120_000L, PING_SKEW=30_000L;
    static boolean control(int kind){return kind==3||kind==4;}
    static final SecureRandom RNG=new SecureRandom();
    static final Base64.Encoder B64=Base64.getUrlEncoder().withoutPadding();
    static final Base64.Decoder DEC=Base64.getUrlDecoder();
    static KeyPair identity() throws GeneralSecurityException {
        KeyPairGenerator g=KeyPairGenerator.getInstance("EC");g.initialize(new ECGenParameterSpec("secp256r1"));return g.generateKeyPair();
    }
    static PublicKey publicKey(byte[] data) throws GeneralSecurityException {
        if(data.length!=91)throw new GeneralSecurityException("Clave inválida");
        PublicKey p=KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(data));
        if(!(p instanceof java.security.interfaces.ECPublicKey))throw new GeneralSecurityException("No EC");
        java.security.interfaces.ECPublicKey ec=(java.security.interfaces.ECPublicKey)p;
        AlgorithmParameters params=AlgorithmParameters.getInstance("EC");params.init(new ECGenParameterSpec("secp256r1"));
        ECParameterSpec expected=params.getParameterSpec(ECParameterSpec.class), actual=ec.getParams();
        if(!actual.getCurve().equals(expected.getCurve())||!actual.getGenerator().equals(expected.getGenerator())||!actual.getOrder().equals(expected.getOrder())||actual.getCofactor()!=expected.getCofactor())throw new GeneralSecurityException("Curva inválida");
        if(!Arrays.equals(p.getEncoded(),data))throw new GeneralSecurityException("Clave no canónica");return p;
    }
    static String code(PublicKey p){return B64.encodeToString(p.getEncoded());}
    static PublicKey contact(String s) throws GeneralSecurityException {return publicKey(DEC.decode(s.trim()));}
    static byte[] hash(byte[] b) throws GeneralSecurityException {return MessageDigest.getInstance("SHA-256").digest(b);}
    static byte[] id(PublicKey p) throws GeneralSecurityException {return Arrays.copyOf(hash(p.getEncoded()),16);}
    static String shortId(PublicKey p){try{return B64.encodeToString(id(p)).substring(0,10);}catch(Exception e){return "?";}}
    static byte[] key(PrivateKey me,PublicKey other,byte[] header) throws GeneralSecurityException {
        KeyAgreement ka=KeyAgreement.getInstance("ECDH");ka.init(me);ka.doPhase(other,true);byte[] secret=ka.generateSecret();
        Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(new byte[32],"HmacSHA256"));byte[] prk=mac.doFinal(secret);
        mac.init(new SecretKeySpec(prk,"HmacSHA256"));mac.update("EnlaceMesh-v2".getBytes(StandardCharsets.US_ASCII));mac.update(header);mac.update((byte)1);byte[] k=mac.doFinal();Arrays.fill(secret,(byte)0);Arrays.fill(prk,(byte)0);return k;
    }
    static final class Packet {
        final UUID uid; final long created; final int kind; final PublicKey from; final byte[] to,nonce,header,body,raw;
        Packet(UUID u,long t,int k,PublicKey f,byte[] d,byte[] n,byte[] h,byte[] b,byte[] r){uid=u;created=t;kind=k;from=f;to=d;nonce=n;header=h;body=b;raw=r;}
        boolean live(long now){return created>=now-(control(kind)?PING_LIFE:LIFE) && created<=now+(control(kind)?PING_SKEW:SKEW);}
        boolean addressed(PublicKey p) throws GeneralSecurityException{return MessageDigest.isEqual(to,id(p));}
    }
    static Packet seal(KeyPair from,PublicKey to,int kind,byte[] body,long now) throws Exception {
        if(kind<1||kind>4||body.length==0||body.length>MAX_TEXT||kind!=1&&body.length!=16)throw new IOException("Tamaño/tipo inválido");
        UUID uid=UUID.randomUUID();byte[] nonce=new byte[12];RNG.nextBytes(nonce);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(bytes);
        d.writeByte(2);d.writeByte(kind);d.writeLong(uid.getMostSignificantBits());d.writeLong(uid.getLeastSignificantBits());d.writeLong(now);d.write(from.getPublic().getEncoded());d.write(id(to));d.write(nonce);d.flush();byte[] header=bytes.toByteArray();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key(from.getPrivate(),to,header),"AES"),new GCMParameterSpec(128,nonce));c.updateAAD(header);d.write(c.doFinal(body));d.flush();return parse(bytes.toByteArray());
    }
    static Packet parse(byte[] raw) throws Exception {
        if(raw.length<162||raw.length>MAX_PACKET)throw new IOException("Paquete inválido");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));if(in.readUnsignedByte()!=2)throw new IOException("Versión");int kind=in.readUnsignedByte();if(kind<1||kind>4)throw new IOException("Tipo");
        UUID u=new UUID(in.readLong(),in.readLong());long t=in.readLong();byte[] f=new byte[91],to=new byte[16],nonce=new byte[12];in.readFully(f);in.readFully(to);in.readFully(nonce);int h=raw.length-in.available();byte[] body=new byte[in.available()];in.readFully(body);
        if(body.length<17||body.length>MAX_TEXT+16||kind!=1&&body.length!=32)throw new IOException("Contenido inválido");return new Packet(u,t,kind,publicKey(f),to,nonce,Arrays.copyOf(raw,h),body,raw.clone());
    }
    static byte[] open(Packet p,KeyPair me,PublicKey other) throws Exception {
        boolean incoming=p.addressed(me.getPublic())&&Arrays.equals(other.getEncoded(),p.from.getEncoded());
        boolean outgoing=Arrays.equals(me.getPublic().getEncoded(),p.from.getEncoded())&&p.addressed(other);
        if(!incoming&&!outgoing)throw new GeneralSecurityException("No destinatario");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key(me.getPrivate(),other,p.header),"AES"),new GCMParameterSpec(128,p.nonce));c.updateAAD(p.header);return c.doFinal(p.body);
    }
    static byte[] uuid(UUID u){return java.nio.ByteBuffer.allocate(16).putLong(u.getMostSignificantBits()).putLong(u.getLeastSignificantBits()).array();}
    static UUID uuid(byte[] b){java.nio.ByteBuffer v=java.nio.ByteBuffer.wrap(b);return new UUID(v.getLong(),v.getLong());}
    static final class Queue {
        final LinkedHashMap<UUID,Packet> entries=new LinkedHashMap<>();
        void prune(long now){entries.values().removeIf(p->!p.live(now));}
        boolean add(Packet p,long now){prune(now);if(control(p.kind)||!p.live(now)||entries.containsKey(p.uid)||entries.size()>=MAX_QUEUE)return false;entries.put(p.uid,p);return true;}
    }
    /** Legacy chunks remain wire compatible; fast inbox allows up to 244 bytes. */
    static List<byte[]> chunks(byte[] frame){return chunks(frame,20);}
    static List<byte[]> chunks(byte[] frame,int limit){if(frame.length==0||frame.length>MAX_PACKET+1||limit<20||limit>244)throw new IllegalArgumentException();int payload=limit-2;List<byte[]> out=new ArrayList<>();for(int i=0,n=0;i<frame.length;i+=payload,n++){int len=Math.min(payload,frame.length-i);byte[] b=new byte[len+2];b[0]=(byte)((i==0?1:0)|(i+len==frame.length?2:0));b[1]=(byte)n;System.arraycopy(frame,i,b,2,len);out.add(b);}return out;}
    static final class Assembly {
        ByteArrayOutputStream b;int next;
        byte[] accept(byte[] part) throws IOException {return accept(part,20);}
        byte[] accept(byte[] part,int limit) throws IOException {
            try{if(part.length<3||part.length>limit||(part[0]&~3)!=0)throw new IOException("Fragmento");int flags=part[0],seq=part[1]&255;if((flags&1)!=0){if(seq!=0)throw new IOException("Inicio");b=new ByteArrayOutputStream();next=0;}if(b==null||seq!=next++)throw new IOException("Orden");b.write(part,2,part.length-2);if(b.size()>MAX_PACKET+1)throw new IOException("Límite");if((flags&2)!=0){byte[] result=b.toByteArray();b=null;return result;}return null;}catch(IOException e){b=null;throw e;}
        }
    }
}
