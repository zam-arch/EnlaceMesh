package com.zg.enlacemesh;
import java.util.*;
public class RadioPolicyTest {
 static int n; static void check(boolean b,String s){if(!b)throw new AssertionError(s);n++;System.out.println("PASS "+s);}
 static byte[] assemble(byte[] frame,int limit)throws Exception{Mesh.Assembly a=new Mesh.Assembly();byte[] out=null;for(byte[] b:Mesh.chunks(frame,limit))out=a.accept(b,limit);return out;}
 public static void main(String[] args)throws Exception{
 byte[] frame=new byte[1025];new Random(5).nextBytes(frame);
 for(int limit:new int[]{20,21,64,182,244})check(Arrays.equals(frame,assemble(frame,limit)),"round trip block "+limit);
 check(Mesh.chunks(new byte[92],244).size()==1,"identity one fast write");
 check(Mesh.chunks(new byte[200],20).size()==12&&Mesh.chunks(new byte[200],244).size()==1,"200-byte frame 12 to 1 writes");
 check(RadioPolicy.chunkLimit(23)==20,"legacy MTU");check(RadioPolicy.chunkLimit(247)==244,"negotiated MTU");check(RadioPolicy.chunkLimit(517)==244,"Android 14 MTU capped");
 try{new Mesh.Assembly().accept(Mesh.chunks(frame,244).get(0));throw new AssertionError("legacy accepted fast chunk");}catch(java.io.IOException expected){check(true,"legacy inbox rejects oversize");}
 check(RadioPolicy.remaining(0,0,RadioPolicy.CONNECT)==6000,"connect timeout");check(RadioPolicy.remaining(17000,0,4000)==1000,"absolute deadline limits write");check(RadioPolicy.remaining(19000,0,4000)==0,"expired deadline");
 check(RadioPolicy.delay(false,false,1,250)==1750,"first retry jitter");check(RadioPolicy.delay(false,false,4,250)==12250,"bounded backoff");check(RadioPolicy.delay(false,false,8,250)==12250,"backoff cap");
 check(RadioPolicy.expedite(1000,8000,500,0)==1700,"urgent respects gap");check(RadioPolicy.expedite(1000,8000,500,1)==8000,"urgent respects failure backoff");
 check(RadioPolicy.delay(true,false,0,250)>RadioPolicy.delay(true,true,0,250),"idle peers polled less often");
 System.out.println("PASS "+n+"/"+n+" radio policy");
 }
}
