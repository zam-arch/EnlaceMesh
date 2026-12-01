package com.zg.enlacemesh;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
public class PullStreamTest {
 static int n; static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);n++;System.out.println("PASS "+s);}
 static byte[] wrap(int kind,byte[] body){byte[] b=new byte[body.length+1];b[0]=(byte)kind;System.arraycopy(body,0,b,1,body.length);return b;}
 static List<byte[]> drain(PullStream p,int limit)throws Exception{List<byte[]> got=new ArrayList<>(),confirmed=new ArrayList<>();Mesh.Assembly a=new Mesh.Assembly();for(int i=0;i<1000;i++){byte[] c=p.confirmPrevious();if(c!=null)confirmed.add(c);byte[] b=p.peek();p.sentResponse();if(PullStream.isEnd(b)){check(a.b==null,"no partial frame at end "+limit);check(got.size()==confirmed.size(),"every accepted frame confirmed "+limit);for(int j=0;j<got.size();j++)check(Arrays.equals(got.get(j),confirmed.get(j)),"exact confirmation "+limit+"/"+j);return got;}byte[] f=a.accept(b,limit);if(f!=null)got.add(f);}throw new AssertionError("unbounded stream");}
 public static void main(String[] args)throws Exception{
 byte[] a=new byte[92],b=new byte[750];new Random(12).nextBytes(a);new Random(13).nextBytes(b);
 for(int limit:new int[]{20,244}){List<byte[]> got=drain(new PullStream(Arrays.asList(a,b),limit),limit);check(got.size()==2&&Arrays.equals(got.get(0),a)&&Arrays.equals(got.get(1),b),"ordered transfer "+limit);}
 PullStream p=new PullStream(Arrays.asList(b),244);byte[] first=p.peek();check(Arrays.equals(first,p.peek()),"response failure leaves cursor unchanged");check(p.confirmPrevious()==null,"no confirmation before response");p.sentResponse();check(p.confirmPrevious()==null,"partial frame not confirmed");check(!Arrays.equals(first,p.peek()),"next fragment after read");
 PullStream interrupted=new PullStream(Arrays.asList(a),244);interrupted.peek();interrupted.sentResponse();check(Arrays.equals(a,new Mesh.Assembly().accept(new PullStream(Arrays.asList(a),244).peek(),244)),"fresh session retries full unconfirmed frame");
 PullStream empty=new PullStream(Collections.emptyList(),20);check(PullStream.isEnd(empty.peek()),"empty stream ends");empty.sentResponse();check(empty.confirmPrevious()==null,"end does not confirm packet");
 KeyPair alice=Mesh.identity(),bob=Mesh.identity();long t=System.currentTimeMillis();Mesh.Packet msg=Mesh.seal(alice,bob.getPublic(),1,"hola".getBytes(StandardCharsets.UTF_8),t);check(Arrays.equals(Mesh.open(msg,bob,alice.getPublic()),"hola".getBytes(StandardCharsets.UTF_8)),"server accepts outgoing encrypted message");Mesh.Packet ack=Mesh.seal(bob,alice.getPublic(),2,Mesh.uuid(msg.uid),t);List<byte[]> response=drain(new PullStream(Arrays.asList(wrap(0,bob.getPublic().getEncoded()),wrap(1,ack.raw)),244),244);Mesh.Packet received=Mesh.parse(Arrays.copyOfRange(response.get(1),1,response.get(1).length));check(Arrays.equals(Mesh.open(received,alice,bob.getPublic()),Mesh.uuid(msg.uid)),"final recipient receipt returns in same simulated session");
 System.out.println("PASS "+n+"/"+n+" pull stream");
 }
}
