package com.zg.enlacemesh;
import java.util.*;
import java.security.*;
public class PeerScheduleTest {
 static int n;static void check(boolean b,String s){if(!b)throw new AssertionError(s);n++;System.out.println("PASS "+s);}
 public static void main(String[] args)throws Exception{
 KeyPair a=Mesh.identity(),b=Mesh.identity();long t=System.currentTimeMillis();
 Mesh.Packet old=Mesh.seal(a,b.getPublic(),1,new byte[]{1},t), newer=Mesh.seal(a,b.getPublic(),1,new byte[]{2},t+1),ack=Mesh.seal(a,b.getPublic(),2,Mesh.uuid(old.uid),t+2);
 List<Mesh.Packet> all=Arrays.asList(old,newer,ack);PeerSchedule s=new PeerSchedule();
 check(s.select("x",all,0).get(0)==ack,"receipt first");
 check(s.select("x",all,0).get(1)==old,"oldest unsent first");
 check(s.select("x",all,1).contains(old),"selection without confirmation does not suppress retries");
 s.mark("x",old.uid,2);check(!s.select("x",all,3).contains(old),"confirmed neighbor transfer suppressed");
 check(s.select("y",all,3).contains(old),"other relay unaffected");
 check(s.select("x",all,120002).contains(old),"periodic recovery refresh");
 check(s.select("x",all,120002).get(2)==old,"fresh work before refresh");
 s.clear();check(s.select("x",all,4).contains(old),"pause resets volatile cache");
 for(int i=0;i<65;i++)s.mark("peer"+i,old.uid,0);check(s.sent.size()==64,"bounded peers");
 for(int i=0;i<170;i++)s.mark("peer64",UUID.randomUUID(),0);check(s.sent.get("peer64").size()==160,"bounded packet knowledge");
 System.out.println("PASS "+n+"/10 scheduler");
 }
}