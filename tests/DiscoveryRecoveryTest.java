package com.zg.enlacemesh;
public final class DiscoveryRecoveryTest {
    static int n;static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);n++;System.out.println("PASS "+label);}
    public static void main(String[] args){
        check(DiscoveryRecovery.retryScan(1)&&DiscoveryRecovery.retryScan(2)&&DiscoveryRecovery.retryScan(3),"scan transient errors");
        check(!DiscoveryRecovery.retryScan(4),"scan unsupported stops");
        check(DiscoveryRecovery.retryScan(5)&&DiscoveryRecovery.retryScan(6),"scan resource and throttle retry");
        check(!DiscoveryRecovery.retryAdvertise(1)&&!DiscoveryRecovery.retryAdvertise(5),"advertise permanent errors stop");
        check(DiscoveryRecovery.retryAdvertise(2)&&DiscoveryRecovery.retryAdvertise(3)&&DiscoveryRecovery.retryAdvertise(4),"advertise transient errors");
        check(DiscoveryRecovery.delay(1)==35000L,"first retry avoids scan start throttling");
        check(DiscoveryRecovery.delay(2)==70000L,"backoff increases");
        check(DiscoveryRecovery.delay(6)==120000L,"backoff capped");
        DiscoveryRecovery scan=new DiscoveryRecovery(),adv=new DiscoveryRecovery();
        for(int i=1;i<=6;i++)check(scan.allowed(scan.failure()),"bounded attempt "+i);
        check(!scan.allowed(scan.failure()),"retry stops after cap");
        check(adv.failure()==1,"advertising independent from scanning");
        scan.healthy();check(scan.failure()==1,"healthy discovery resets backoff");
        AuditBook audit=new AuditBook();audit.event("Recuperación búsqueda BLE · código 2");audit.event("Recuperación anuncio BLE · código 4");audit.event("Búsqueda BLE detenida · código 4");audit.event("Entrada BLE vencida · cierre solicitado");
        check(audit.scanRestarts==1&&audit.advertiseRestarts==1&&audit.discoveryStopped==1&&audit.staleInbound==1&&audit.sessions==0,"audit separates discovery from sessions");
        System.out.println("PASS "+n+"/18 DiscoveryRecovery");
    }
}
