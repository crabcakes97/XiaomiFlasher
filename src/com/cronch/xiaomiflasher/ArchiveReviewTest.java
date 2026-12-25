package com.cronch.xiaomiflasher;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;
import java.util.*;
public class ArchiveReviewTest{
 static void put(ZipOutputStream z,String n,byte[] b)throws Exception{z.putNextEntry(new ZipEntry(n));z.write(b);z.closeEntry();}
 static void tarEntry(OutputStream out,String name,byte[] data)throws Exception{
  byte[] h=new byte[512];byte[] n=name.getBytes(StandardCharsets.UTF_8);System.arraycopy(n,0,h,0,n.length);
  byte[] size=String.format(Locale.ROOT,"%011o",data.length).getBytes(StandardCharsets.US_ASCII);System.arraycopy(size,0,h,124,size.length);
  h[156]='0';Arrays.fill(h,148,156,(byte)' ');long sum=0;for(byte b:h)sum+=b&255;
  byte[] c=String.format(Locale.ROOT,"%06o",sum).getBytes(StandardCharsets.US_ASCII);System.arraycopy(c,0,h,148,c.length);h[154]=0;h[155]=' ';
  out.write(h);out.write(data);out.write(new byte[(512-data.length%512)%512]);
 }
 static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  String s="fastboot %* getvar product 2>&1 | findstr /c:\"product: testdevice\"\nfastboot %* flash super %~dp0images\\super.img\n";
  ByteArrayOutputStream raw=new ByteArrayOutputStream();
  try(ZipOutputStream z=new ZipOutputStream(raw)){put(z,"root/flash_all.bat",s.getBytes(StandardCharsets.UTF_8));put(z,"root/images/super.img",new byte[8192]);}
  byte[] validZip=raw.toByteArray(); ArchiveReview zip=ArchiveReview.inspect(new ByteArrayInputStream(validZip),null);
  check(zip.report("testdevice").contains("Product match: yes")&&zip.report("testdevice").contains("8192 bytes"),"ZIP plan");
  raw.reset();try(GZIPOutputStream g=new GZIPOutputStream(raw)){tarEntry(g,"root/flash_all.bat",s.getBytes(StandardCharsets.UTF_8));tarEntry(g,"root/images/super.img",new byte[8192]);g.write(new byte[1024]);}
  ArchiveReview tar=ArchiveReview.inspect(new ByteArrayInputStream(raw.toByteArray()),null);
  check(tar.report("testdevice").contains("Product match: yes"),"TGZ plan");
  boolean bad=false;try{ArchiveReview.inspect(new ByteArrayInputStream(Arrays.copyOf(raw.toByteArray(),raw.size()-15)),null);}catch(IOException e){bad=true;}check(bad,"truncated TGZ refused");
  raw.reset();try(ZipOutputStream z=new ZipOutputStream(raw)){put(z,"../bad",new byte[2]);}
  bad=false;try{ArchiveReview.inspect(new ByteArrayInputStream(raw.toByteArray()),null);}catch(IOException e){bad=true;}check(bad,"invalid path refused");
  bad=false;try{ArchiveReview.inspect(new ByteArrayInputStream(validZip),(n,e)->{throw new InterruptedIOException();});}catch(InterruptedIOException e){bad=true;}check(bad,"cancellation");
  check(ImageReview.inspect(new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8)),null).contains("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),"SHA-256");
  // Synthetic 10 GB stream, no real file or allocation proportional to size. Exercise long-byte counts.
  ArchiveReview r=new ArchiveReview(null);r.entry("root/images/super.img",10_000_000_000L,null);r.scripts.put("root/flash_all.bat",s);
  check(r.report("testdevice").contains("10000000000 bytes"),"64-bit package size");
  System.out.println("PASS: ZIP/TGZ model plan; truncation, invalid path, cancellation; SHA-256; 10 GB metadata");
 }
}
