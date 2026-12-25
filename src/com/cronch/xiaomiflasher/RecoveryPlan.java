package com.cronch.xiaomiflasher;
import java.io.*;
import java.security.*;
import java.util.*;
import java.util.regex.*;

final class RecoveryPlan {
    static final long SIZE=100L*1024*1024;
    interface Transport { String call(String... args) throws Exception; }
    final String serial, slot, hash;
    final File image;
    RecoveryPlan(String s,String a,String h,File f){serial=s;slot=a;hash=h;image=f;}
    static String serial(Transport t)throws Exception {
        Matcher m=Pattern.compile("(?m)^([A-Za-z0-9_.-]+)\\s+fastboot[ \\t]*$").matcher(t.call("devices"));
        if(!m.find())throw new IOException("No single USB fastboot device");
        String s=m.group(1); if(m.find())throw new IOException("Multiple fastboot devices");
        return s;
    }
    static String var(Transport t,String s,String v)throws Exception {
        String out=t.call("-s",s,"getvar",v);
        Matcher m=Pattern.compile("(?m)^\\s*(?:\\(bootloader\\)\\s*)?"+Pattern.quote(v)+":[ \\t]*([^\\r\\n]+)$").matcher(out);
        if(!m.find())throw new IOException("Cannot verify "+v);
        String val=m.group(1).trim();
        if(m.find())throw new IOException("Ambiguous "+v); return val;
    }
    static void eq(String actual,String expected,String item)throws IOException{
        if(!expected.equals(actual))throw new IOException(item+" not confirmed: "+actual);
    }
    static String digest(File f)throws Exception {
        MessageDigest d=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(f)){byte[] b=new byte[65536]; for(int n;(n=in.read(b))!=-1;)d.update(b,0,n);}
        StringBuilder out=new StringBuilder();for(byte x:d.digest())out.append(String.format(Locale.ROOT,"%02x",x&255));return out.toString();
    }
    static void header(File img)throws Exception{
        if(img.length()!=SIZE)throw new IOException("Expected exact 100 MiB dedicated recovery image");
        try(RandomAccessFile in=new RandomAccessFile(img,"r")){
            byte[] buf=new byte[4096];in.readFully(buf);
            if(!Arrays.equals(Arrays.copyOf(buf,8),new byte[]{65,78,68,82,79,73,68,33}))throw new IOException("Invalid Android image header");
            java.nio.ByteBuffer h=java.nio.ByteBuffer.wrap(buf).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            long k=h.getInt(8)&0xffffffffL,r=h.getInt(12)&0xffffffffL;
            if(h.getInt(40)!=4||k!=0||r==0||4096+r>SIZE)throw new IOException("Image does not match supported dedicated recovery format");
        }
    }
    static RecoveryPlan inspect(Transport t, File image)throws Exception{
        header(image);
        String serial=serial(t);
        if(!"haotian".equals(var(t,serial,"product")))throw new IOException("No verified recovery write profile for this product");
        eq(var(t,serial,"unlocked"),"yes","Already unlocked bootloader");
        eq(var(t,serial,"is-userspace"),"no","Bootloader fastboot mode");
        eq(var(t,serial,"has-slot:recovery"),"yes","Slotted dedicated recovery");
        String slot=var(t,serial,"current-slot");
        if(!slot.equals("a")&&!slot.equals("b"))throw new IOException("Invalid current slot");
        String size=var(t,serial,"partition-size:recovery_"+slot);
        if(!size.matches("0[xX][0-9a-fA-F]{1,16}")||Long.parseUnsignedLong(size.substring(2),16)!=SIZE)throw new IOException("Recovery partition size mismatch");
        return new RecoveryPlan(serial,slot,digest(image),image);
    }
    String execute(Transport t)throws Exception {
        RecoveryPlan current=inspect(t,image);
        if(!serial.equals(current.serial)||!slot.equals(current.slot)||!hash.equals(current.hash))throw new IOException("Device, slot or image changed; confirm again");
        // One dedicated partition only. No unlock, relock, wipe, slot changes, or reboot.
        return t.call("-s",serial,"flash","recovery_"+slot,image.getAbsolutePath());
    }
}
