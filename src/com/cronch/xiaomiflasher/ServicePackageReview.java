package com.cronch.xiaomiflasher;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
/** Stock firmware manifest inspection only; never opens USB or sends commands. */
final class ServicePackageReview {
 static final int LIMIT=2*1024*1024;
 static byte[] read(InputStream in)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];
  for(int n;(n=in.read(buf))!=-1;){if(out.size()+n>LIMIT)throw new IOException("Manifest too large");out.write(buf,0,n);}return out.toByteArray();
 }
 static String scatter(InputStream in)throws IOException{
  String text=new String(read(in),StandardCharsets.UTF_8);String platform="unconfirmed";int entries=0;
  List<String> list=new ArrayList<>();String part=null,file=null;
  Pattern kv=Pattern.compile("^\\s*(?:-\\s*)?(platform|partition_name|file_name)\\s*:\\s*([^#\\r\\n]+)");
  for(String line:text.split("\\R")){
   Matcher m=kv.matcher(line);if(!m.find())continue;String key=m.group(1),v=m.group(2).trim();
   if(v.length()>240)throw new IOException("Invalid metadata field");
   if(key.equals("platform"))platform=v;
   if(key.equals("partition_name")){if(part!=null){entries++;if(list.size()<200)list.add(part+" — "+(file==null?"no file specified":file));}part=v;file=null;}
   if(key.equals("file_name"))file=v;
  }
  if(part!=null){entries++;if(list.size()<200)list.add(part+" — "+(file==null?"no file specified":file));}
  if(entries==0)throw new IOException("No MediaTek scatter entries found");
  return "MEDIATEK MANIFEST\nPlatform: "+platform+"\nEntries: "+entries+"\n"+String.join("\n",list)+"\n\nInspection only. No device or signed DA compatibility established.";
 }
 static String xml(InputStream in)throws Exception{
  byte[] content=read(in);String raw=new String(content,StandardCharsets.UTF_8);
  if(raw.contains("<!DOCTYPE")||raw.contains("<!ENTITY")||raw.indexOf(0)>=0)throw new IOException("DTD and encoding extensions are disabled");
  DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(false);f.setExpandEntityReferences(false);
  f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
  f.setFeature("http://xml.org/sax/features/external-general-entities",false);
  f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
  Document doc=f.newDocumentBuilder().parse(new ByteArrayInputStream(content));NodeList records=doc.getElementsByTagName("program");
  if(records.getLength()==0)throw new IOException("No Qualcomm rawprogram entries found");
  StringBuilder b=new StringBuilder("QUALCOMM MANIFEST\nEntries: "+records.getLength()+"\n");
  for(int i=0;i<Math.min(records.getLength(),200);i++){
   Element e=(Element)records.item(i);String name=e.getAttribute("filename"),label=e.getAttribute("label");
   if(name.length()>240||label.length()>240)throw new IOException("Invalid metadata field");
   b.append(label.isEmpty()?"(unnamed)":label).append(" — ").append(name.isEmpty()?"no file specified":name).append("\n");
  }
  return b.append("\nInspection only. Programmer authorization, signatures and device compatibility are not established.").toString();
 }
}
