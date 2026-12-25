package com.cronch.xiaomiflasher;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
/** Read-only streaming package inventory. Never extracts or executes scripts. */
final class ArchiveReview {
    interface Progress { void report(long bytes,int entries) throws IOException; }
    static final long MAX=128L*1024*1024*1024;
    static final int MAX_ENTRIES=12000, MAX_SCRIPT=1024*1024;
    final Map<String,Long> sizes=new LinkedHashMap<>();
    final Map<String,String> scripts=new LinkedHashMap<>();
    long total;
    int entries;
    final Progress progress;
    ArchiveReview(Progress p){progress=p;}
    static String clean(String name)throws IOException {
        if(name.startsWith("./"))name=name.substring(2);
        if(name.startsWith("/")||name.contains("\\")||name.indexOf(0)>=0)throw new IOException("Unsafe archive path");
        for(String component:name.split("/"))if(component.equals("..")||component.equals("."))throw new IOException("Unsafe archive path");
        return name;
    }
    void account(int n)throws IOException{
        total=Math.addExact(total,n);if(total>MAX)throw new IOException("Archive exceeds 128 GiB inspection limit");
        if(progress!=null)progress.report(total,entries);
    }
    long consume(InputStream in,long length,ByteArrayOutputStream keep)throws IOException {
        byte[] buf=new byte[1024*1024];long done=0;
        while(length<0||done<length){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Inspection canceled");
            int want=(int)(length<0?buf.length:Math.min(buf.length,length-done));
            if(want==0)break;
            int n=in.read(buf,0,want);
            if(n<0){if(length>=0)throw new EOFException("Truncated entry");break;}
            if(n==0)continue;
            account(n);done+=n;
            if(keep!=null){if(done>MAX_SCRIPT)throw new IOException("Metadata exceeds limit");keep.write(buf,0,n);}
        }
        return done;
    }
    boolean script(String n){return n.endsWith("/flash_all.bat")||n.equals("flash_all.bat")||n.endsWith("/flash_all.sh")||n.equals("flash_all.sh");}
    void entry(String name,long size,String script)throws IOException{
        if(sizes.put(name,size)!=null)throw new IOException("Duplicate archive path: "+name);
        if(script!=null)scripts.put(name,script);
    }
    void zip(InputStream in)throws IOException{
        try(ZipInputStream z=new ZipInputStream(in)){
            for(ZipEntry e;(e=z.getNextEntry())!=null;){
                if(++entries>MAX_ENTRIES)throw new IOException("Too many archive entries");
                String name=clean(e.getName());ByteArrayOutputStream keep=script(name)?new ByteArrayOutputStream():null;
                long n=consume(z,-1,keep);if(!e.isDirectory())entry(name,n,keep==null?null:keep.toString("UTF-8"));
                z.closeEntry();
            }
        }
    }
    static String str(byte[] h,int off,int len){int end=off;while(end<off+len&&h[end]!=0)end++;return new String(h,off,end-off,StandardCharsets.UTF_8);}
    static long oct(byte[] h,int start,int len)throws IOException{
        String value=str(h,start,len).trim();
        try{return value.isEmpty()?0:Long.parseLong(value,8);}catch(NumberFormatException e){throw new IOException("Unsupported TAR numeric format");}
    }
    void tar(InputStream source)throws IOException {
        try(InputStream in=new GZIPInputStream(source,1024*1024)){
            byte[] h=new byte[512];String longName=null;
            while(true){
                new DataInputStream(in).readFully(h);boolean zero=true;for(byte b:h)if(b!=0){zero=false;break;}if(zero)break;
                if(++entries>MAX_ENTRIES)throw new IOException("Too many archive entries");
                long expected=oct(h,148,8),sum=0;for(int i=0;i<512;i++)sum+=(i>=148&&i<156)?32:h[i]&255;
                if(expected!=sum)throw new IOException("Invalid TAR header checksum");
                long size=oct(h,124,12);if(size<0||size>MAX)throw new IOException("Invalid TAR size");
                char type=(char)h[156];
                String path=str(h,0,100),prefix=str(h,345,155);
                if(!prefix.isEmpty()&&str(h,257,6).startsWith("ustar"))path=prefix+"/"+path;
                if(type=='L'){ByteArrayOutputStream keep=new ByteArrayOutputStream();consume(in,size,keep);longName=str(keep.toByteArray(),0,keep.size()).trim();}
                else {
                    String name=clean(longName==null?path:longName);longName=null;
                    if(type=='x'||type=='g')throw new IOException("PAX TAR metadata not supported; extract package manually and inspect folder");
                    if(type=='0'||type==0){ByteArrayOutputStream keep=script(name)?new ByteArrayOutputStream():null;consume(in,size,keep);entry(name,size,keep==null?null:keep.toString("UTF-8"));}
                    else if(type=='5')consume(in,size,null);
                    else throw new IOException("Unsupported TAR entry type; no data extracted");
                }
                consume(in,(512-(size%512))%512,null);
            }
            // Drain the gzip footer to verify its CRC (bounded; no extraction).
            consume(in,-1,null);
        }
    }
    static ArchiveReview inspect(InputStream raw,Progress p)throws IOException{
        BufferedInputStream in=new BufferedInputStream(raw,1024*1024);in.mark(8);int a=in.read(),b=in.read();in.reset();
        ArchiveReview r=new ArchiveReview(p);
        if(a==0x1f&&b==0x8b)r.tar(in);else if(a=='P'&&b=='K')r.zip(in);else throw new IOException("Select ZIP or gzip-compressed TAR");
        if(r.entries==0)throw new IOException("Empty archive");return r;
    }
    String report(String product){
        StringBuilder out=new StringBuilder("ARCHIVE REVIEW • READ ONLY\nEntries: "+entries+"\nContent bytes scanned: "+total+"\n");
        List<String> candidates=new ArrayList<>(scripts.keySet()); Collections.sort(candidates);
        if(candidates.isEmpty()){out.append("No flash_all script. Could be a recovery/update ZIP; fastboot compatibility not established.\n");for(Map.Entry<String,Long> e:sizes.entrySet()){if(out.length()>16000){out.append("…\n");break;}out.append(e.getKey()).append(" — ").append(e.getValue()).append(" bytes\n");}}
        else{
            for(String n:candidates){String root=n.substring(0,n.lastIndexOf('/')+1),imagePrefix=root+"images/";Map<String,Long> images=new HashMap<>();
                for(Map.Entry<String,Long> e:sizes.entrySet())if(e.getKey().startsWith(imagePrefix)&&!e.getKey().substring(imagePrefix.length()).contains("/"))images.put(e.getKey().substring(imagePrefix.length()),e.getValue());
                out.append("\nScript: ").append(n).append("\n").append(RomPlan.inspect(scripts.get(n),images,product)).append("\n");
            }
        }
        return out.toString();
    }
}
