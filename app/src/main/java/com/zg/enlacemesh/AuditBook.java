package com.zg.enlacemesh;

import java.security.*;
import java.util.*;

/** Local, aggregate diagnostics. Never stores message text, keys or peer addresses. */
final class AuditBook {
    int sessions, failures, timeouts, framesSent, framesAccepted, framesRejected, queued, received, receipts, relayed, pingAnswers, pingTimeouts, pingSent, pongSent, unknownPing, noPull, overlaps, scanRestarts, advertiseRestarts, discoveryStopped, staleInbound;
    void event(String s){
        if(s.startsWith("Red activa · enviados"))sessions++;
        else if(s.startsWith("Tiempo agotado")){failures++;timeouts++;}
        else if(s.startsWith("Conexión BLE cerrada")||s.startsWith("Lectura BLE interrumpida")||s.startsWith("Escritura BLE rechazada")||s.startsWith("Límite total de intercambio")||s.startsWith("Bluetooth ocupado")||s.startsWith("Error de escritura BLE")||s.startsWith("Error de lectura BLE")||s.startsWith("No se pudo conectar"))failures++;
        else if(s.equals("Mensaje en cola"))queued++;
        else if(s.equals("Mensaje recibido y guardado"))received++;
        else if(s.equals("Recibo final validado"))receipts++;
        else if(s.equals("Paquete de retransmisión guardado"))relayed++;
        else if(s.startsWith("PONG autenticado"))pingAnswers++;
        else if(s.equals("PING confirmado por GATT"))pingSent++;
        else if(s.equals("PONG confirmado por GATT"))pongSent++;
        else if(s.startsWith("PING no verificado"))unknownPing++;
        else if(s.startsWith("PULL no disponible"))noPull++;
        else if(s.startsWith("Sesiones simultáneas BLE"))overlaps++;
        else if(s.startsWith("Ping sin respuesta"))pingTimeouts++;
        else if(s.startsWith("Recuperación búsqueda BLE"))scanRestarts++;
        else if(s.startsWith("Recuperación anuncio BLE"))advertiseRestarts++;
        else if(s.startsWith("Búsqueda BLE detenida")||s.startsWith("Anuncio BLE detenido"))discoveryStopped++;
        else if(s.startsWith("Entrada BLE vencida"))staleInbound++;
    }
    String report(){return "Sesiones BLE completas: "+sessions+"\nFallos BLE observados: "+failures+" (plazos: "+timeouts+")\nTramas salientes confirmadas por GATT: "+framesSent+"\nTramas entrantes aceptadas: "+framesAccepted+" · rechazadas: "+framesRejected+"\nTextos encolados: "+queued+" · recibidos: "+received+"\nRecibos finales autenticados: "+receipts+"\nPaquetes de retransmisión guardados: "+relayed+"\nPong autenticados: "+pingAnswers+" · vencidos: "+pingTimeouts+"\nPING/PONG confirmados por GATT: "+pingSent+" / "+pongSent+" · PING de contacto no guardado: "+unknownPing+"\nSesiones sin PULL: "+noPull+" · solapamientos observados: "+overlaps+"\nReintentos búsqueda/anuncio programados: "+scanRestarts+" / "+advertiseRestarts+" · descubrimiento detenido: "+discoveryStopped+" · entradas vencidas: "+staleInbound;}
    static String selfTest(){
        StringBuilder result=new StringBuilder();
        try {
            KeyPair a=Mesh.identity(),b=Mesh.identity(),c=Mesh.identity();long wall=System.currentTimeMillis();
            Mesh.Packet text=Mesh.seal(a,c.getPublic(),1,new byte[]{42},wall);
            require(Arrays.equals(Mesh.open(Mesh.parse(text.raw),c,a.getPublic()),new byte[]{42}));result.append("PASS cifrado y descifrado sintético\n");
            byte[] changed=text.raw.clone();changed[changed.length-1]^=1;boolean rejected=false;try{Mesh.open(Mesh.parse(changed),c,a.getPublic());}catch(GeneralSecurityException expected){rejected=true;}require(rejected);result.append("PASS rechazo de manipulación\n");
            Mesh.Queue q=new Mesh.Queue();require(q.add(text,wall)&&!q.add(text,wall));result.append("PASS deduplicación de texto\n");
            Mesh.Assembly assembly=new Mesh.Assembly();byte[] rebuilt=null;for(byte[] part:Mesh.chunks(text.raw,20))rebuilt=assembly.accept(part,20);require(Arrays.equals(rebuilt,text.raw));result.append("PASS fragmentación BLE sintética\n");
            PingBook pa=new PingBook(),pb=new PingBook(),pc=new PingBook();require(pa.start(a,c.getPublic(),wall,100));Mesh.Packet ping=pa.queue.values().iterator().next();require(pb.receive(ping,b,false,wall,110)==PingBook.RELAYED);require(pc.receive(ping,c,true,wall,120)==PingBook.REPLIED);Mesh.Packet pong=pc.queue.values().iterator().next();require(pb.receive(pong,b,false,wall,130)==PingBook.RELAYED);require(pa.receive(pong,a,true,wall,140)==PingBook.ANSWERED&&pa.rtt==40);result.append("PASS ping A-B-C simulado\n");
            return result.append("5/5 comprobaciones sintéticas. No prueban radio física, alcance ni seguridad completa.").toString();
        }catch(Exception e){return result.append("FAIL autoprueba: ").append(e.getClass().getSimpleName()).toString();}
    }
    static String localCheck(KeyPair identity,Collection<Mesh.Packet> packets,Collection<PublicKey> contacts,long now){
        int ok=0, relay=0, expired=0, invalid=0, unverifiable=0;
        try{KeyPair test=Mesh.identity();Mesh.Packet probe=Mesh.seal(identity,test.getPublic(),1,new byte[]{1},now);require(Arrays.equals(Mesh.open(probe,test,identity.getPublic()),new byte[]{1}));}catch(Exception e){return "FAIL: la identidad local no supera la prueba de correspondencia de claves";}
        for(Mesh.Packet p:packets)try{Mesh.Packet parsed=Mesh.parse(p.raw);if(!parsed.uid.equals(p.uid)||Mesh.control(p.kind)){invalid++;continue;}if(!p.live(now)){expired++;continue;}if(p.addressed(identity.getPublic())){Mesh.open(p,identity,p.from);ok++;}else if(Arrays.equals(p.from.getEncoded(),identity.getPublic().getEncoded())){PublicKey other=null;for(PublicKey key:contacts)if(p.addressed(key)){other=key;break;}if(other==null){unverifiable++;continue;}Mesh.open(p,identity,other);ok++;}else relay++;}catch(Exception e){invalid++;}
        return "Identidad: PASS correspondencia de claves\nPaquetes propios/recibidos autenticados: "+ok+"\nTramas de retransmisión (solo estructura): "+relay+"\nVencidos: "+expired+" · sin contacto: "+unverifiable+" · inválidos: "+invalid;
    }
    static void require(boolean ok){if(!ok)throw new IllegalStateException("audit assertion");}
}
