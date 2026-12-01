package com.zg.enlacemesh;
import java.util.*;
/** One ordered GATT read stream. A subsequent read confirms the previous response;
 * the client requests it only after successful assembly and local acceptance.
 * No cursor or confirmation survives a disconnected session. */
final class PullStream {
    static final byte[] END={0};
    final ArrayDeque<byte[]> frames=new ArrayDeque<>(),chunks=new ArrayDeque<>();
    final int limit; byte[] current; boolean awaiting;
    PullStream(List<byte[]> batch,int limit){this.limit=limit;for(byte[] f:batch)frames.add(f.clone());}
    static boolean isEnd(byte[] b){return b.length==1&&b[0]==0;}
    byte[] confirmPrevious(){if(!awaiting)return null;awaiting=false;chunks.removeFirst();if(!chunks.isEmpty())return null;byte[] done=current;current=null;return done;}
    byte[] peek(){if(chunks.isEmpty()&&!frames.isEmpty()){current=frames.removeFirst();chunks.addAll(Mesh.chunks(current,limit));}return chunks.isEmpty()?END.clone():chunks.peekFirst().clone();}
    void sentResponse(){if(!chunks.isEmpty())awaiting=true;}
}
