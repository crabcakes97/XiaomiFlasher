package com.cronch.xiaomiflasher;
import java.io.*;
import java.util.*;
import java.util.regex.*;
/** Inspects vendor scripts as data, never executes them. */
public final class RomPlan {
    private static final Pattern PRODUCT = Pattern.compile("(?i)product:\\\\?\\s*([a-z0-9_]+)");
    private static final Pattern IMAGE = Pattern.compile("(?i)\\bflash\\s+([a-z0-9_]+)\\s+\"?(?:%~dp0|\\$\\{?path\\}?[/\\\\]?|\\$\\{?dir\\}?[/\\\\]?)?[/\\\\]?images[/\\\\]([a-z0-9_.-]+)\"?");
    public static String inspect(String script, Map<String,Long> files, String connectedProduct) {
        StringBuilder out=new StringBuilder("DRY RUN — no commands will execute.\n");
        Set<String> products=new HashSet<>(), seen=new HashSet<>();
        int flashes=0, unresolved=0;
        for(String line:script.split("\\R")) {
            if(line.length()>4096) throw new IllegalArgumentException("Script line too long");
            if(line.trim().startsWith("#")||line.trim().toLowerCase(Locale.ROOT).startsWith("rem ")) continue;
            Matcher p=PRODUCT.matcher(line);
            if(line.toLowerCase(Locale.ROOT).contains("getvar product")) while(p.find()) products.add(p.group(1).toLowerCase(Locale.ROOT));
            Matcher m=IMAGE.matcher(line);
            if(m.find()) {
                String part=m.group(1),file=m.group(2);
                if(!seen.add(part+":"+file)) out.append("WARNING: repeated entry\n");
                Long size=files.get(file);
                out.append(part).append(" ← ").append(file).append(size==null?" [MISSING]":" ("+size+" bytes)").append("\n");
                if(size==null||size<=0) unresolved++;
                flashes++;
            } else if(line.matches("(?i).*\\bflash\\s+.*")) { unresolved++; out.append("Unrecognized flash line (not executed)\n"); }
            if(line.matches("(?i).*\\b(lock|unlock|erase|format|set_active|set-active|oem|flashing)\\b.*")) out.append("WARNING: state-changing line ignored\n");
            if(line.toLowerCase(Locale.ROOT).contains("anti")) out.append("NOTICE: rollback check present; not validated\n");
        }
        out.append("Script products: ").append(products).append("\n");
        out.append("Connected product: ").append(connectedProduct==null?"unverified":connectedProduct).append("\n");
        out.append("Product match: ").append(products.size()==1&&connectedProduct!=null&&products.contains(connectedProduct)?"yes":"not proven").append("\n");
        out.append("Image references: ").append(flashes).append("; unresolved: ").append(unresolved).append("\n");
        return out.append("Preview only. Anti-rollback, signatures, device partition sizes, and write sequence are not validated. No flash or erase actions enabled.").toString();
    }
    public static void main(String[] args) {
        String s="fastboot %* getvar product 2>&1 | findstr /c:\"product: haotian\"\nfastboot %* flash super %~dp0images\\super.img\nfastboot %* flash boot %~dp0images\\boot.img\nfastboot erase userdata\nfastboot flashing lock\n";
        String plan=inspect(s,Collections.singletonMap("super.img",10_000_000_000L), "haotian");
        if(!plan.contains("Product match: yes") || !plan.contains("10000000000 bytes") || !plan.contains("boot.img [MISSING]") || !plan.contains("unresolved: 1")) throw new AssertionError(plan);
        if(!inspect(s,Collections.emptyMap(),"dada").contains("Product match: not proven")) throw new AssertionError();
        System.out.println(plan);
    }
}
