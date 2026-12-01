package com.zg.enlacemesh;
import java.util.*;
public final class ChatViewportTest {
    static int n;static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);n++;System.out.println("PASS "+name);}
    public static void main(String[] args){
        check(ChatViewport.maxScroll(200,400)==0,"short chat no scroll");
        check(ChatViewport.maxScroll(700,400)==300,"scroll range");
        check(ChatViewport.follow(false,290,300,72),"follow near bottom");
        check(!ChatViewport.follow(false,20,300,72),"preserve reading older messages");
        check(ChatViewport.follow(true,20,300,72),"explicit send or open follows bottom");
        check(ChatViewport.target(false,20,700)==20,"preserve position after append");
        check(ChatViewport.target(false,400,100)==100,"clamp after expiry");
        check(ChatViewport.target(true,20,700)==700,"follow new bottom");
        check(ChatViewport.isPrefix(Arrays.asList(1,2),Arrays.asList(1,2,3)),"append preserves existing views");
        check(ChatViewport.isPrefix(Arrays.asList(1,2),Arrays.asList(1,2)),"receipt-only preserves existing views");
        check(!ChatViewport.isPrefix(Arrays.asList(1,2),Arrays.asList(1,3,2)),"reordered history rebuilds");
        check(!ChatViewport.isPrefix(Arrays.asList(1,2),Arrays.asList(2)),"expired history rebuilds");
        System.out.println("PASS "+n+"/12 ChatViewport");
    }
}
