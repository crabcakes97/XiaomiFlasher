package com.cronch.xiaomiflasher;
import java.io.*;import java.nio.charset.StandardCharsets;
public final class ServicePackageReviewTest {
 static ByteArrayInputStream in(String s){return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));}
 public static void main(String[] args)throws Exception{
  String sc=ServicePackageReview.scatter(in("platform: MT0000\n- partition_name: system\n  file_name: system.img\n- partition_name: vendor\n  file_name: vendor.img\n"));
  if(!sc.contains("Entries: 2")||!sc.contains("system.img"))throw new AssertionError();
  String xml=ServicePackageReview.xml(in("<data><program label=\"system\" filename=\"system.img\"/></data>"));
  if(!xml.contains("Entries: 1")||!xml.contains("system.img"))throw new AssertionError();
  boolean refused=false;try{ServicePackageReview.xml(in("<!DOCTYPE data [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><data>&x;</data>"));}catch(Exception e){refused=true;}
  if(!refused)throw new AssertionError("External XML entity allowed");
  System.out.println("PASS: stock scatter and rawprogram inventory; hostile XML rejected");
 }
}
