package com.cronch.xiaomiflasher;
import java.util.*;
final class AdbToolsTest {
 static final class Fake implements AdbTools.Transport {String devices="List of devices attached\nabc device usb:1-1 product:test\n";List<String> called; public String call(String... a){if(a[0].equals("devices"))return devices;called=Arrays.asList(a);return "OK";}}
 public static void main(String[] args)throws Exception{
  Fake f=new Fake();if(!AdbTools.target(f).equals("abc"))throw new AssertionError();
  AdbTools.execute(f,AdbTools.Action.BATTERY,"abc");if(!f.called.equals(Arrays.asList("-s","abc","shell","dumpsys","battery")))throw new AssertionError();
  f.called=null;try{AdbTools.execute(f,AdbTools.Action.RECOVERY,"xyz");throw new AssertionError();}catch(java.io.IOException expected){}if(f.called!=null)throw new AssertionError();
  for(String bad:new String[]{"abc unauthorized usb:1-1", "abc offline usb:1-1", "abc device usb:1-1\ndef device usb:1-2", "192.168.1.1:5555 device", "abc;bad device usb:1-1"}){f.devices=bad;try{AdbTools.target(f);throw new AssertionError(bad);}catch(java.io.IOException expected){}}
  System.out.println("PASS: authorized USB target, fixed command, swapped target and unsafe targets rejected");
 }
}
