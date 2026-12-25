package com.cronch.xiaomiflasher;
import java.io.*;import java.nio.charset.StandardCharsets;
final class QualcommLogReviewTest {
 public static void main(String[] args)throws Exception{
  String result=QualcommLogReview.inspect(new ByteArrayInputStream("Sahara session\nFirehose\nAuthentication failed\nDevice disconnected\nTimeout error\nserial: private-value\n".getBytes(StandardCharsets.UTF_8)));
  for(String s:new String[]{"Lines: 6","Sahara mentions: 1","Firehose mentions: 1","Authentication/signature mentions: 1","Disconnect mentions: 1","Timeout mentions: 1","Error/failure mentions: 2"})if(!result.contains(s))throw new AssertionError(s);
  if(result.contains("private-value"))throw new AssertionError("Raw log content leaked");
  try{QualcommLogReview.inspect(new ByteArrayInputStream(new byte[]{1,0,2}));throw new AssertionError("Binary accepted");}catch(IOException expected){}
  try{QualcommLogReview.inspect(new ByteArrayInputStream(new byte[ServicePackageReview.LIMIT+1]));throw new AssertionError("Oversize input accepted");}catch(IOException expected){}
  System.out.println("PASS: bounded offline Qualcomm log review; binary/oversize rejection; no raw log output");
 }
}
