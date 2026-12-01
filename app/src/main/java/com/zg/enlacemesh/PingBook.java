package com.zg.enlacemesh;

import java.security.*;
import java.util.*;

/** Ephemeral authenticated probes. No probe consumes a persistent chat slot. */
final class PingBook {
    static final int CAP=32, SEEN_CAP=128, IGNORED=0, RELAYED=1, REPLIED=2, ANSWERED=3, FULL=-1;
    static final long TIMEOUT=60_000, INTERVAL=5_000;
    final LinkedHashMap<UUID,Mesh.Packet> queue=new LinkedHashMap<>();
    final LinkedHashMap<UUID,Long> seen=new LinkedHashMap<>();
    final PeerSchedule schedule=new PeerSchedule(5000);
    int expiredCount;
    PublicKey target;
    UUID request;
    byte[] token;
    long started, lastStart=-INTERVAL, rtt=-1;
    boolean pending, timedOut;

    void prune(long wall){queue.values().removeIf(p->!p.live(wall));seen.values().removeIf(t->t<wall);}
    boolean expire(long elapsed){if(pending&&elapsed-started>=TIMEOUT){pending=false;timedOut=true;expiredCount++;queue.remove(request);return true;}return false;}
    boolean start(KeyPair me,PublicKey peer,long wall,long elapsed) throws Exception {
        expire(elapsed);prune(wall);
        if(pending||elapsed-lastStart<INTERVAL||queue.size()>=CAP||Arrays.equals(me.getPublic().getEncoded(),peer.getEncoded()))return false;
        byte[] challenge=Mesh.uuid(UUID.randomUUID());Mesh.Packet p=Mesh.seal(me,peer,3,challenge,wall);
        queue.put(p.uid,p);target=peer;request=p.uid;token=challenge;started=lastStart=elapsed;rtt=-1;timedOut=false;pending=true;return true;
    }
    int receive(Mesh.Packet p,KeyPair me,boolean known,long wall,long elapsed) throws Exception {
        expire(elapsed);prune(wall);
        if(!Mesh.control(p.kind)||!p.live(wall)||Arrays.equals(me.getPublic().getEncoded(),p.from.getEncoded()))return IGNORED;
        if(!p.addressed(me.getPublic())){
            if(queue.containsKey(p.uid))return IGNORED;
            if(queue.size()>=CAP)return FULL;
            queue.put(p.uid,p);return RELAYED;
        }
        if(!known)return IGNORED; // do not act as a responder to arbitrary strangers
        byte[] clear=Mesh.open(p,me,p.from);
        if(p.kind==4){
            if(!pending||!Arrays.equals(target.getEncoded(),p.from.getEncoded())||!MessageDigest.isEqual(token,clear))return IGNORED;
            rtt=elapsed-started;pending=false;queue.remove(request);return ANSWERED;
        }
        if(seen.containsKey(p.uid))return IGNORED;
        if(queue.size()>=CAP||seen.size()>=SEEN_CAP)return FULL;
        Mesh.Packet reply=Mesh.seal(me,p.from,4,clear,wall);
        queue.put(reply.uid,reply);seen.put(p.uid,p.created+Mesh.PING_LIFE);return REPLIED;
    }
    List<Mesh.Packet> select(String peer,long wall,long elapsed,int slots){
        expire(elapsed);prune(wall);if(slots<=0)return Collections.emptyList();
        List<Mesh.Packet> due=schedule.select(peer,queue.values(),elapsed);
        return new ArrayList<>(due.subList(0,Math.min(1,due.size())));
    }
    String status(PublicKey peer,long elapsed){
        expire(elapsed);
        if(peer==null||target==null||!Arrays.equals(peer.getEncoded(),target.getEncoded()))return "Sin prueba de conectividad";
        if(pending)return "Ping pendiente · "+Math.max(0,(TIMEOUT-(elapsed-started)+999)/1000)+" s";
        if(timedOut)return "Sin respuesta · no confirma ausencia de ruta";
        return "Respuesta autenticada · "+rtt+" ms RTT";
    }
}
