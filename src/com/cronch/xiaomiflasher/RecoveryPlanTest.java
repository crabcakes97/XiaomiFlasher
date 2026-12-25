package com.cronch.xiaomiflasher;
import java.io.*;
import java.nio.*;
import java.util.*;
final class RecoveryPlanTest{
 public static void main(String[]a)throws Exception{
    File f=File.createTempFile("recovery-test-", ".img");
    try{
      try(RandomAccessFile out=new RandomAccessFile(f,"rw")){
         ByteBuffer b=ByteBuffer.allocate(4096).order(ByteOrder.LITTLE_ENDIAN);b.put("ANDROID!".getBytes()); b.putInt(8,0);b.putInt(12,4096);b.putInt(40,4);out.setLength(RecoveryPlan.SIZE);out.write(b.array());
      }
      Map<String,String> vars=new HashMap<>();
      vars.put("product","haotian");vars.put("unlocked","yes");vars.put("is-userspace","no");vars.put("has-slot:recovery","yes");vars.put("current-slot","b");vars.put("partition-size:recovery_b","0x6400000");vars.put("partition-size:recovery_a","0x6400000");
      List<String> writes=new ArrayList<>();
      RecoveryPlan.Transport t=x->{if(x[0].equals("devices"))return "testserial fastboot\n";if(x[2].equals("getvar"))return x[3]+": "+vars.get(x[3]);if(x[2].equals("flash")){writes.add(x[3]);return "OKAY";}throw new AssertionError(Arrays.toString(x));};
      RecoveryPlan p=RecoveryPlan.inspect(t,f);if(!writes.isEmpty())throw new AssertionError();
      vars.put("current-slot","a");try{p.execute(t);throw new AssertionError("slot change accepted");}catch(IOException expected){}
      vars.put("current-slot","b");vars.put("unlocked","no");try{p.execute(t);throw new AssertionError("locked accepted");}catch(IOException expected){}
      vars.put("unlocked","yes");vars.put("product","dada");try{p.execute(t);throw new AssertionError("wrong product accepted");}catch(IOException expected){}
      vars.put("product","haotian");vars.put("partition-size:recovery_b","0x5000000");try{p.execute(t);throw new AssertionError("size mismatch accepted");}catch(IOException expected){}
      vars.put("partition-size:recovery_b","0x6400000");
      if(!writes.isEmpty())throw new AssertionError("write during invalid check");
      p.execute(t);if(!writes.equals(Collections.singletonList("recovery_b")))throw new AssertionError(writes);
      System.out.println("PASS: exact one-slot write, changed-slot/locked/wrong-product/partition-size refusals");
    }finally{f.delete();}
 }
}
