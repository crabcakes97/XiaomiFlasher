package com.cronch.xiaomiflasher;
import java.io.IOException;
import java.util.*;
import java.util.regex.*;
/** Explicit USB target and fixed, ordinary ADB operations only. */
final class AdbTools {
 interface Transport { String call(String... args)throws Exception; }
 static final class Action {
  static final Action BATTERY=new Action("shell","dumpsys","battery"), STORAGE=new Action("shell","df","-h","/data"),
    CRASH_LOG=new Action("logcat","-b","crash","-d","-t","100"), SYSTEM=new Action("reboot"),
    RECOVERY=new Action("reboot","recovery"), BOOTLOADER=new Action("reboot","bootloader");
  private final String[] args; private Action(String... args){this.args=args;}
  boolean reboot(){return args[0].equals("reboot");}
 }
 static String target(Transport t)throws Exception {
  String result=t.call("devices","-l");String allowed=null;int usb=0;
  for(String line:result.split("\\R")){
   Matcher m=Pattern.compile("^([A-Za-z0-9_.-]+)\\s+(\\S+)(?:\\s+.*)?$").matcher(line.trim());
   if(m.matches()&&line.matches(".*\\susb:[^\\s]+.*")){usb++;if(m.group(2).equals("device"))allowed=m.group(1);}
  }
  if(usb!=1||allowed==null)throw new IOException("Connect exactly one authorized USB Android device. Approve USB debugging on the target.");
  return allowed;
 }
 static String execute(Transport t,Action a,String confirmed)throws Exception {
  String serial=target(t);if(!serial.equals(confirmed))throw new IOException("USB target changed; reconnect and confirm again.");
  ArrayList<String> args=new ArrayList<>();args.add("-s");args.add(serial);Collections.addAll(args,a.args);
  return t.call(args.toArray(new String[0]));
 }
}
