package com.zg.enlacemesh;
import java.io.*;
import java.util.*;
public class WireTest {
 static int count=0;
 static void check(boolean value){if(!value)throw new AssertionError();count++;}
 static byte[] encode(Wire.Frame f)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();Wire.write(new DataOutputStream(b),f);return b.toByteArray();}
 static Wire.Frame decode(byte[] b)throws IOException{return Wire.read(new DataInputStream(new ByteArrayInputStream(b)));}
 interface Task{void run()throws Exception;}
 static void reject(Task t)throws Exception{try{t.run();throw new AssertionError("accepted invalid input");}catch(IOException expected){count++;}}
 public static void main(String[] args)throws Exception{
   Wire.Frame f=Wire.message("Hola Santa Marta 🌊 ñ");byte[] b=encode(f);
   check(decode(b).equals(f));check(decode(encode(Wire.ack(f.id()))).equals(Wire.ack(f.id())));
   check(decode(encode(Wire.message("x".repeat(8192)))).text().length()==8192);
   reject(()->encode(Wire.message("x".repeat(8193))));reject(()->encode(Wire.message("")));
   reject(()->encode(new Wire.Frame(2,f.id(),"x")));reject(()->encode(new Wire.Frame(3,f.id(),"x")));
   reject(()->decode(Arrays.copyOf(b,b.length-1)));byte[] bad=b.clone();bad[0]=0;reject(()->decode(bad));
   byte[] invalid=b.clone();invalid[21]=127;reject(()->decode(invalid));byte[] malformed=b.clone();malformed[25]=(byte)0xff;reject(()->decode(malformed));
   ByteArrayOutputStream stream=new ByteArrayOutputStream();stream.write(b);stream.write(encode(Wire.ack(f.id())));DataInputStream in=new DataInputStream(new ByteArrayInputStream(stream.toByteArray()));check(Wire.read(in).equals(f));check(Wire.read(in).equals(Wire.ack(f.id())));
   System.out.println("PASS: "+count+" protocol assertions");
 }
}
