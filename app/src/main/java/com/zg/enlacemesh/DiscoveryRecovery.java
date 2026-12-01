package com.zg.enlacemesh;

/** Retry policy for explicit Android discovery failures, not absence of neighbors. */
final class DiscoveryRecovery {
    static final int MAX_ATTEMPTS=6;
    static boolean retryScan(int error){return error!=4;}
    static boolean retryAdvertise(int error){return error==2||error==3||error==4;}
    static long delay(int attempt){return Math.min(120000L,35000L*(1L<<Math.min(2,Math.max(0,attempt-1))));}
    private int failures;
    int failure(){return ++failures;}
    void healthy(){failures=0;}
    boolean allowed(int attempt){return attempt<=MAX_ATTEMPTS;}
}
