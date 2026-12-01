package com.zg.enlacemesh;
import java.security.*;
import java.util.*;

public final class PingBookTest {
    static int count;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("PASS "+name);count++;}
    static Mesh.Packet first(PingBook book){return book.queue.values().iterator().next();}
    public static void main(String[] args)throws Exception{
        KeyPair a=Mesh.identity(),b=Mesh.identity(),c=Mesh.identity();long wall=1_800_000_000_000L,elapsed=1000;
        PingBook pa=new PingBook(),pb=new PingBook(),pc=new PingBook();
        check(pa.start(a,c.getPublic(),wall,elapsed),"probe starts without route");Mesh.Packet ping=first(pa);
        check(ping.kind==3&&ping.live(wall),"valid PING envelope");
        check(!pa.start(a,c.getPublic(),wall,elapsed+1),"single active probe");
        check(!new Mesh.Queue().add(ping,wall),"probe excluded from persistent text queue");
        check(pa.select("B",wall,elapsed,0).isEmpty(),"full text batch leaves no control slot");
        check(pa.select("B",wall,elapsed,1).size()==1,"one spare control slot");
        check(pb.receive(Mesh.parse(ping.raw),b,false,wall+100,elapsed+100)==PingBook.RELAYED,"B stores encrypted probe");
        check(pb.receive(ping,b,false,wall+110,elapsed+110)==PingBook.IGNORED,"relay deduplicates");
        try{Mesh.open(ping,b,a.getPublic());throw new AssertionError("relay decrypted");}catch(GeneralSecurityException ex){check(true,"relay cannot decrypt challenge");}
        check(pc.receive(ping,c,false,wall+200,elapsed+200)==PingBook.IGNORED,"unknown contact cannot trigger reply");
        check(pc.receive(ping,c,true,wall+200,elapsed+200)==PingBook.REPLIED,"C authenticates and responds");
        Mesh.Packet pong=first(pc);check(pong.kind==4,"PONG envelope");
        check(pc.receive(ping,c,true,wall+210,elapsed+210)==PingBook.IGNORED,"duplicate request does not create reply storm");
        Mesh.Packet spoof=Mesh.seal(b,a.getPublic(),4,pa.token,wall+300);
        check(pa.receive(spoof,a,true,wall+300,elapsed+300)==PingBook.IGNORED&&pa.pending,"wrong peer cannot satisfy probe");
        Mesh.Packet wrong=Mesh.seal(c,a.getPublic(),4,new byte[16],wall+300);
        check(pa.receive(wrong,a,true,wall+300,elapsed+300)==PingBook.IGNORED,"wrong challenge rejected");
        byte[] damaged=pong.raw.clone();damaged[damaged.length-1]^=1;
        try{pa.receive(Mesh.parse(damaged),a,true,wall+300,elapsed+300);throw new AssertionError("tamper accepted");}catch(GeneralSecurityException ex){check(true,"tampered PONG rejected");}
        check(pb.receive(pong,b,false,wall+400,elapsed+400)==PingBook.RELAYED,"B stores encrypted return");
        check(pa.receive(Mesh.parse(pong.raw),a,true,wall+800,elapsed+800)==PingBook.ANSWERED,"A receives authenticated multi-hop response");
        check(pa.rtt==800&&!pa.pending&&pa.queue.isEmpty(),"monotonic RTT and request removed");
        check(pa.receive(pong,a,true,wall+900,elapsed+900)==PingBook.IGNORED,"duplicate response ignored");
        check(!pa.start(a,c.getPublic(),wall+900,elapsed+900),"global cooldown");
        check(pa.start(a,c.getPublic(),wall+6000,elapsed+6000),"new probe after cooldown");
        check(pa.expire(elapsed+66000)&&pa.timedOut&&pa.queue.isEmpty(),"timeout removes request");
        check(pa.receive(pong,a,true,wall+66000,elapsed+66000)==PingBook.IGNORED,"late response cannot satisfy expired probe");
        check(!ping.live(wall+Mesh.PING_LIFE+1),"control short expiry");pb.prune(wall+Mesh.PING_LIFE+1000);check(pb.queue.isEmpty(),"relay control pruned");
        PingBook saturated=new PingBook();for(int i=0;i<PingBook.CAP;i++)saturated.receive(Mesh.seal(a,c.getPublic(),3,Mesh.uuid(UUID.randomUUID()),wall),b,false,wall,elapsed);
        check(saturated.queue.size()==PingBook.CAP&&saturated.receive(ping,b,false,wall,elapsed)==PingBook.FULL,"relay control capacity bounded");
        Mesh.Queue text=new Mesh.Queue();check(text.add(Mesh.seal(a,c.getPublic(),1,new byte[]{1},wall),wall),"text unaffected by control saturation");
        try{Mesh.seal(a,c.getPublic(),3,new byte[15],wall);throw new AssertionError("wrong length");}catch(java.io.IOException ex){check(true,"control body size strict");}
        check(new PingBook().status(c.getPublic(),elapsed).equals("Sin prueba de conectividad"),"restart resets ephemeral result");
        System.out.println("PASS "+count+"/"+count+" PingBook");
    }
}
