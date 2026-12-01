package com.zg.enlacemesh;
import java.security.*;
import java.util.*;
public final class ProfileCardTest {
    static int n;
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);System.out.println("PASS "+label);n++;}
    static void reject(String raw,String label)throws Exception{try{ProfileCard.parse(raw);}catch(Exception ex){check(true,label);return;}throw new AssertionError(label);}
    static void invalid(String raw,int max,String label){try{ProfileCard.clean(raw,max);}catch(IllegalArgumentException ex){check(true,label);return;}throw new AssertionError(label);}
    public static void main(String[] args)throws Exception{
        KeyPair a=Mesh.identity();String key=Mesh.code(a.getPublic());
        check(ProfileCard.parse(key).name.isEmpty(),"legacy public code accepted");
        check(ProfileCard.encode(a.getPublic(),"").equals(key),"optional empty name shares code only");
        String card=ProfileCard.encode(a.getPublic(),"  María 🌊  ");ProfileCard p=ProfileCard.parse(card);
        check(p.name.equals("María 🌊"),"trim and Unicode round trip");
        check(Arrays.equals(a.getPublic().getEncoded(),p.key.getEncoded()),"identity preserved");
        check(ProfileCard.parse(card.replace("\n","\r\n")).name.equals(p.name),"Windows line endings");
        check(ProfileCard.initial("🌊María").equals("🌊"),"non BMP avatar initial");
        check(ProfileCard.clean("🌊".repeat(40),40).codePointCount(0,80)==40,"code point limit");
        invalid("🌊".repeat(41),40,"overlong name rejected");
        invalid("line\nname",40,"newlines rejected");
        invalid("a\u202eb",40,"bidi override rejected");
        invalid("a\ud800",40,"unpaired surrogate rejected");
        invalid("a".repeat(121),120,"overlong about rejected");
        reject(card+"\nextra","extra fields rejected");
        reject(ProfileCard.HEADER+"\n"+key+"\n_w","malformed UTF-8 rejected");
        reject(ProfileCard.HEADER+"\n"+key+"\nYQ==","noncanonical name rejected");
        reject(ProfileCard.HEADER+"\ninvalid\nYQ","invalid public key rejected");
        check(!card.contains("profile_about"),"card has no about field");
        System.out.println("PASS "+n+"/"+n+" profile cards");
    }
}
