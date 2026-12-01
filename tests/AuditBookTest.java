package com.zg.enlacemesh;
public final class AuditBookTest {
    public static void main(String[] args)throws Exception{
        AuditBook a=new AuditBook();a.event("Red activa · enviados 1");a.event("Tiempo agotado · fase CONNECT");a.event("Conexión BLE cerrada · código 19");a.event("Mensaje en cola");a.event("Mensaje recibido y guardado");a.event("Recibo final validado");a.event("Paquete de retransmisión guardado");a.event("PONG autenticado · RTT 5 ms");a.event("Ping sin respuesta en 60 s");a.event("Identidad recibida");
        AuditBook.require(a.sessions==1&&a.failures==2&&a.timeouts==1&&a.queued==1&&a.received==1&&a.receipts==1&&a.relayed==1&&a.pingAnswers==1&&a.pingTimeouts==1);System.out.println("PASS aggregate counters distinguish transport and final receipts");
        String result=AuditBook.selfTest();System.out.println(result);AuditBook.require(result.contains("5/5")&&!result.contains("FAIL"));System.out.println("PASS runtime self-test succeeds");
        java.security.KeyPair me=Mesh.identity(), other=Mesh.identity(), relay=Mesh.identity();long now=System.currentTimeMillis();
        Mesh.Packet own=Mesh.seal(me,other.getPublic(),1,new byte[]{1},now), foreign=Mesh.seal(other,relay.getPublic(),1,new byte[]{2},now);
        String integrity=AuditBook.localCheck(me,java.util.Arrays.asList(own,foreign),java.util.Collections.singletonList(other.getPublic()),now);
        AuditBook.require(integrity.contains("autenticados: 1")&&integrity.contains("estructura): 1")&&integrity.contains("inválidos: 0"));System.out.println("PASS local audit distinguishes authenticated text from opaque relay");
    }
}
