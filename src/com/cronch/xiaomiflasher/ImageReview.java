package com.cronch.xiaomiflasher;
import java.io.*;
import java.security.*;
import java.util.*;
final class ImageReview {
    static String inspect(InputStream in,ArchiveReview.Progress p)throws Exception{
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        byte[] buf=new byte[1024*1024],head=new byte[8];long total=0;
        for(int n;(n=in.read(buf))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Canceled");
            if(total+n>ArchiveReview.MAX)throw new IOException("File exceeds 128 GiB inspection limit");
            if(total<8)System.arraycopy(buf,0,head,(int)total,Math.min(n,8-(int)total));
            hash.update(buf,0,n);total+=n;if(p!=null)p.report(total,1);
        }
        String type=Arrays.equals(head,new byte[]{65,78,68,82,79,73,68,33})?"Android boot/recovery image header":(head[0]==0x3a&&head[1]==(byte)0xff&&head[2]==0x26&&head[3]==(byte)0xed?"Android sparse image header":"Unknown/raw file");
        StringBuilder h=new StringBuilder();for(byte b:hash.digest())h.append(String.format(Locale.ROOT,"%02x",b&255));
        return "Type: "+type+"\nBytes: "+total+"\nSHA-256: "+h+"\nHeader/hash only; not model compatibility or OEM signature verification.";
    }
}
