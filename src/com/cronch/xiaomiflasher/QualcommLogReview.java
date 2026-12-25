package com.cronch.xiaomiflasher;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
/** Offline review of an existing, user-supplied authorized service-tool text log. */
final class QualcommLogReview {
 static String inspect(InputStream in)throws IOException {
  byte[] data=ServicePackageReview.read(in);
  String t=new String(data,StandardCharsets.UTF_8);
  if(t.indexOf(0)>=0)throw new IOException("Select a text log, not a binary capture or programmer.");
  int lines=0,sahara=0,firehose=0,auth=0,timeouts=0,disconnects=0,errors=0;
  for(String line:t.split("\\R")){
   if(line.trim().isEmpty())continue;lines++;
   String s=line.toLowerCase(Locale.ROOT);
   if(s.contains("sahara"))sahara++;
   if(s.contains("firehose"))firehose++;
   if(s.contains("authentication")||s.contains("authorization")||s.contains("signature"))auth++;
   if(s.contains("timeout")||s.contains("timed out"))timeouts++;
   if(s.contains("disconnect")||s.contains("device removed"))disconnects++;
   if(s.contains("error")||s.contains("failed"))errors++;
  }
  return "QUALCOMM SERVICE LOG — OFFLINE REVIEW\nLines: "+lines+"\nSahara mentions: "+sahara+"\nFirehose mentions: "+firehose+"\nAuthentication/signature mentions: "+auth+"\nTimeout mentions: "+timeouts+"\nDisconnect mentions: "+disconnects+"\nError/failure mentions: "+errors+"\n\nCounts are text observations, not protocol validation or proof of authorization. No device opened; no file uploaded to a device. Use the manufacturer-authorized service tool for actual operations.";
 }
}
