package com.zg.enlacemesh;
/** Pure timing and transport policy; clock values are elapsed realtime milliseconds. */
final class RadioPolicy {
    static final long CONNECT=6000, DISCOVER=5000, MTU=3500, WRITE=4000, TOTAL=18000;
    static final long MIN_GAP=1200, IDLE=7000, BUSY=1800, FAST_RETRY=120000, PEER_STALE=12000, INBOUND_STALE=24000;
    static long overlapDelay(long jitter){return 2500+Math.max(0,Math.min(4000,jitter));}
    static int chunkLimit(int mtu){return Math.max(20,Math.min(244,mtu-3));}
    static long delay(boolean success,boolean busy,int failures,long jitter){return (success?(busy?BUSY:IDLE):Math.min(12000,1500L*(1L<<Math.min(3,Math.max(0,failures-1)))))+jitter;}
    static long expedite(long now,long due,long lastFinish,int failures){return failures>0?due:Math.min(due,Math.max(now,lastFinish+MIN_GAP));}
    static long remaining(long now,long start,long stage){return Math.max(0,Math.min(stage,TOTAL-(now-start)));}
}
