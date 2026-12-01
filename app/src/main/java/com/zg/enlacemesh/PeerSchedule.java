package com.zg.enlacemesh;
import java.util.*;
/** Volatile per-neighbor knowledge. Only successful full GATT writes count. */
final class PeerSchedule {
    static final long REFRESH=120000;
    final long refresh;
    PeerSchedule(){this(REFRESH);}
    PeerSchedule(long refresh){if(refresh<=0)throw new IllegalArgumentException("refresh");this.refresh=refresh;}
    final LinkedHashMap<String,LinkedHashMap<UUID,Long>> sent=new LinkedHashMap<>(16,.75f,true);
    void mark(String peer,UUID id,long now){
        if(!sent.containsKey(peer)&&sent.size()>=64)sent.remove(sent.keySet().iterator().next());
        LinkedHashMap<UUID,Long> m=sent.computeIfAbsent(peer,k->new LinkedHashMap<>());
        m.remove(id);m.put(id,now);while(m.size()>Mesh.MAX_QUEUE)m.remove(m.keySet().iterator().next());
    }
    List<Mesh.Packet> select(String peer,Collection<Mesh.Packet> packets,long now){
        Map<UUID,Long> m=sent.get(peer);List<Mesh.Packet> due=new ArrayList<>();
        for(Mesh.Packet p:packets){Long t=m==null?null:m.get(p.uid);if(t==null||now-t>=refresh)due.add(p);}
        // Never-confirmed first, receipts before text, oldest first within each class.
        due.sort(Comparator.<Mesh.Packet>comparingInt(p->m!=null&&m.containsKey(p.uid)?1:0).thenComparingInt(p->p.kind==2?0:1).thenComparingLong(p->p.created));
        return new ArrayList<>(due.subList(0,Math.min(4,due.size())));
    }
    void clear(){sent.clear();}
}
