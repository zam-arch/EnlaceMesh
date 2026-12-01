package com.zg.enlacemesh;
import java.util.List;
/** Pure scroll policy; never requests focus or changes the keyboard. */
final class ChatViewport {
    static int maxScroll(int content,int viewport){return Math.max(0,content-Math.max(0,viewport));}
    static boolean follow(boolean explicit,int y,int max,int tolerance){return explicit||max-Math.max(0,y)<=Math.max(0,tolerance);}
    static int target(boolean follow,int previous,int max){return follow?Math.max(0,max):Math.max(0,Math.min(previous,max));}
    static boolean isPrefix(List<?> old,List<?> next){return old.size()<=next.size()&&next.subList(0,old.size()).equals(old);}
}
