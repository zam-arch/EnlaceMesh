package com.zg.enlacemesh;
import java.security.*;
import java.util.*;

/** Reserve one due control slot; leave at least three slots for text/receipts.
 * Endpoint history stays local; only locally originated or transit packets travel. */
final class BatchPolicy {
    static List<Mesh.Packet> select(PeerSchedule text, PingBook control, String peer,
            Collection<Mesh.Packet> packets, PublicKey local, long wall, long elapsed) {
        List<Mesh.Packet> result=new ArrayList<>(control.select(peer,wall,elapsed,1));
        List<Mesh.Packet> eligible=new ArrayList<>();
        for(Mesh.Packet p:packets){
            try{if(!Mesh.control(p.kind)&&p.live(wall)&&!p.addressed(local))eligible.add(p);}
            catch(GeneralSecurityException e){throw new IllegalStateException("SHA-256 unavailable",e);}
        }
        List<Mesh.Packet> due=text.select(peer,eligible,elapsed);
        result.addAll(due.subList(0,Math.min(4-result.size(),due.size())));
        return result;
    }
}
