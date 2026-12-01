package com.zg.enlacemesh;
import java.security.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
public final class MeshTest {
    static int count;
    static void check(boolean v,String name){if(!v)throw new AssertionError(name);System.out.println("PASS "+name);count++;}
    interface Checked {void run() throws Exception;}
    static void rejects(Checked f,String name){try{f.run();throw new AssertionError(name);}catch(Exception e){check(true,name);}}
    static byte[] reconstruct(byte[] b) throws Exception {Mesh.Assembly a=new Mesh.Assembly();byte[] result=null;for(byte[] p:Mesh.chunks(b))result=a.accept(p);return result;}
    public static void main(String[] args) throws Exception {
        KeyPair a=Mesh.identity(),b=Mesh.identity(),c=Mesh.identity();long now=System.currentTimeMillis();byte[] text="Hola desde otro barrio 🌎".getBytes(StandardCharsets.UTF_8);
        check(Arrays.equals(Mesh.contact(Mesh.code(a.getPublic())).getEncoded(),a.getPublic().getEncoded()),"contact code roundtrip");
        Mesh.Packet p=Mesh.seal(a,c.getPublic(),1,text,now);
        check(Arrays.equals(Mesh.open(p,c,a.getPublic()),text),"recipient decrypts");
        check(Arrays.equals(Mesh.open(p,a,c.getPublic()),text),"sender history decrypts");
        rejects(()->Mesh.open(p,b,a.getPublic()),"relay cannot decrypt");
        rejects(()->Mesh.open(p,c,b.getPublic()),"wrong sender rejected");
        byte[] changed=p.raw.clone();changed[changed.length-1]^=1;byte[] cipherTamper=changed;rejects(()->Mesh.open(Mesh.parse(cipherTamper),c,a.getPublic()),"ciphertext tamper rejected");
        changed=p.raw.clone();changed[25]^=1;byte[] headerTamper=changed;rejects(()->Mesh.open(Mesh.parse(headerTamper),c,a.getPublic()),"header tamper rejected");
        Mesh.Queue qa=new Mesh.Queue(),qb=new Mesh.Queue(),qc=new Mesh.Queue();
        check(qa.add(p,now),"A queues while offline");
        Mesh.Packet relayed=Mesh.parse(reconstruct(p.raw));check(qb.add(relayed,now),"B stores after meeting A");
        check(!qb.add(relayed,now),"B rejects duplicate");
        Mesh.Packet received=Mesh.parse(reconstruct(qb.entries.get(p.uid).raw));check(qc.add(received,now+60000),"C receives later from B with no A-C link");
        check(Arrays.equals(Mesh.open(received,c,a.getPublic()),text),"C decrypts multi-hop message");
        Mesh.Packet ack=Mesh.seal(c,a.getPublic(),2,Mesh.uuid(received.uid),now+60000);check(qb.add(Mesh.parse(reconstruct(ack.raw)),now+60000),"B stores return receipt");
        Mesh.Packet ackAtA=Mesh.parse(reconstruct(qb.entries.get(ack.uid).raw));check(Mesh.uuid(Mesh.open(ackAtA,a,c.getPublic())).equals(p.uid),"A verifies final receipt");
        rejects(()->Mesh.open(ack,b,c.getPublic()),"B cannot read receipt");
        check(!p.live(now+Mesh.LIFE+1),"expiry enforced");qb.prune(now+Mesh.LIFE+60001);check(qb.entries.isEmpty(),"expired queue cleared");
        Mesh.Packet future=Mesh.seal(a,c.getPublic(),1,text,now+Mesh.SKEW+1);check(!qa.add(future,now),"future packet rejected");
        byte[] max=new byte[Mesh.MAX_TEXT];Arrays.fill(max,(byte)7);Mesh.Packet big=Mesh.seal(a,c.getPublic(),1,max,now);check(Arrays.equals(reconstruct(big.raw),big.raw),"maximum payload fragmentation");
        rejects(()->Mesh.seal(a,c.getPublic(),1,new byte[513],now),"oversized text rejected");
        rejects(()->new Mesh.Assembly().accept(new byte[]{0,1,1}),"missing first fragment rejected");
        Mesh.Assembly asm=new Mesh.Assembly();List<byte[]> chunks=Mesh.chunks(big.raw);asm.accept(chunks.get(0));rejects(()->asm.accept(chunks.get(2)),"out-of-order fragment rejected");
        check(Arrays.equals(reconstruct(a.getPublic().getEncoded()),a.getPublic().getEncoded()),"identity fragmentation");
        rejects(()->Mesh.parse(new byte[1025]),"oversized wire rejected");
        rejects(()->Mesh.contact("bad"),"invalid contact rejected");
        check(!Arrays.equals(Mesh.seal(a,c.getPublic(),1,text,now).raw,p.raw),"randomized encryption");
        Mesh.Queue bounded=new Mesh.Queue();for(int i=0;i<Mesh.MAX_QUEUE;i++)bounded.add(Mesh.seal(a,c.getPublic(),1,text,now),now);check(bounded.entries.size()==Mesh.MAX_QUEUE&&!bounded.add(p,now),"queue bound enforced");
        System.out.println("PASS "+count+"/"+count);
    }
}
