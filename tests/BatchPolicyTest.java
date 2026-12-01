package com.zg.enlacemesh;
import java.security.*;
import java.util.*;

public final class BatchPolicyTest {
    static int n;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);n++;System.out.println("PASS "+name);}
    public static void main(String[] args)throws Exception{
        KeyPair a=Mesh.identity(),b=Mesh.identity(),c=Mesh.identity();long wall=1800000000000L,t=1000;
        List<Mesh.Packet> history=new ArrayList<>();
        for(int i=0;i<93;i++)history.add(Mesh.seal(a,b.getPublic(),1,new byte[]{(byte)i},wall+i));
        Mesh.Packet received=Mesh.seal(b,a.getPublic(),1,new byte[]{1},wall-100);
        Mesh.Packet receipt=Mesh.seal(b,a.getPublic(),2,Mesh.uuid(history.get(0).uid),wall-99);
        Mesh.Packet relay=Mesh.seal(b,c.getPublic(),1,new byte[]{3},wall-98);
        history.add(received);history.add(receipt);history.add(relay);
        PeerSchedule text=new PeerSchedule();PingBook control=new PingBook();
        List<Mesh.Packet> batch=BatchPolicy.select(text,control,"B",history,a.getPublic(),wall+100,t);
        check(batch.size()==4&&batch.contains(relay),"idle control leaves four data slots and transit still travels");
        check(!batch.contains(received)&&!batch.contains(receipt),"endpoint history never forwarded");
        check(control.start(a,c.getPublic(),wall+100,t),"start with 96 stored packets");
        Mesh.Packet ping=control.queue.values().iterator().next();
        batch=BatchPolicy.select(text,control,"B",history,a.getPublic(),wall+100,t);
        check(batch.size()==4&&batch.get(0)==ping,"PING reserves first slot under full backlog");
        check(batch.stream().filter(p->p.kind==1||p.kind==2).count()==3,"three text slots preserved");
        control.schedule.mark("B",ping.uid,t);
        check(!BatchPolicy.select(text,control,"B",history,a.getPublic(),wall+100,t+4999).contains(ping),"control retry rate bounded");
        check(BatchPolicy.select(text,control,"B",history,a.getPublic(),wall+100,t+5000).get(0)==ping,"control retry before timeout");
        check(BatchPolicy.select(text,control,"C",history,a.getPublic(),wall+100,t+1).get(0)==ping,"new relay immediately eligible");
        PingBook pb=new PingBook(),pc=new PingBook();
        check(pb.receive(ping,b,false,wall+100,t+10)==PingBook.RELAYED,"B stores probe");
        check(BatchPolicy.select(new PeerSchedule(),pb,"C",history,b.getPublic(),wall+100,t+11).get(0)==ping,"relay sends control even under backlog");
        check(pc.receive(ping,c,true,wall+100,t+20)==PingBook.REPLIED,"C replies");
        Mesh.Packet pong=pc.queue.values().iterator().next();
        check(BatchPolicy.select(new PeerSchedule(),pc,"B",history,c.getPublic(),wall+100,t+21).get(0)==pong,"PONG reserves return slot");
        check(control.receive(pong,a,true,wall+100,t+30)==PingBook.ANSWERED,"authenticated answer independent of backlog");
        check(control.start(a,c.getPublic(),wall+6000,t+6000),"second ping starts");
        control.status(c.getPublic(),t+66000);control.expire(t+66001);
        check(control.expiredCount==1&&control.timedOut,"expiry counted once even when status expires it");
        check(RadioPolicy.overlapDelay(0)==2500&&RadioPolicy.overlapDelay(4000)==6500,"overlap defers outgoing with wider random delay");
        AuditBook audit=new AuditBook();for(String s:new String[]{"PING confirmado por GATT","PONG confirmado por GATT","PING no verificado · contacto no guardado","PULL no disponible · sesión solo envío","Sesiones simultáneas BLE · intercambio en curso"})audit.event(s);
        check(audit.pingSent==1&&audit.pongSent==1&&audit.unknownPing==1&&audit.noPull==1&&audit.overlaps==1&&audit.pingAnswers==0,"audit distinguishes transport from authenticated response");
        System.out.println("PASS "+n+"/"+n+" BatchPolicy");
    }
}
