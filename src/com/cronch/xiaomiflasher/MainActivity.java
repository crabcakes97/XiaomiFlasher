package com.cronch.xiaomiflasher;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.*;
import android.view.View;
import android.view.Gravity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.hardware.usb.UsbManager;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbConstants;
import java.io.*;
import java.util.*;
import java.util.regex.*;

public final class MainActivity extends Activity {
    static final int BG=0xff0d1015, PANEL=0xff171c24, LINE=0xff35404c, INK=0xfff0f3f7, DIM=0xffaab5c3, ORANGE=0xffff791a, GREEN=0xff6be5a2;
    TextView output, status, summary, romSummary, usbSummary, adbSummary, bromSummary, edlSummary, daSummary, authSummary, programmerSummary, qualcommLogSummary, bromPreflight;
    final boolean[] bromPresent=new boolean[3];
    final ArrayList<Button> serviceButtons=new ArrayList<>();
    Button scan, folder, recovery, archiveButton, hashButton, cancelInspection, adbButton, detailButton;
    volatile Thread inspector;
    final Button[] nav=new Button[8];
    final ScrollView[] tabs=new ScrollView[8];
    String product;
    boolean working;
    int selected;
    int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+0.5f);}
    GradientDrawable shape(int color,int stroke,int radius){
      GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));
      if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    TextView label(String text,int size,int color,boolean bold){
      TextView t=new TextView(this);t.setText(text);t.setTextColor(color);t.setTextSize(size);
      t.setTypeface(Typeface.create(bold?"sans-serif-condensed":"sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));t.setLineSpacing(dp(3),1f);return t;
    }
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    void add(LinearLayout parent, View child,int gap){
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);parent.addView(child,lp);
    }
    LinearLayout card(LinearLayout parent,String title,String hint){
      LinearLayout l=column();l.setPadding(dp(16),dp(15),dp(16),dp(16));l.setBackground(shape(PANEL,LINE,12));add(parent,l,12);
      TextView t=label(title,13,ORANGE,true);t.setLetterSpacing(.12f);add(l,t,0);
      if(!hint.isEmpty())add(l,label(hint,13,DIM,false),8);return l;
    }
    Button button(String text,boolean primary){
      Button b=new Button(this);b.setText(text);b.setTextSize(14);b.setAllCaps(false);
      b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setMinHeight(dp(52));b.setMinimumHeight(dp(52));
      b.setPadding(dp(12),dp(8),dp(12),dp(8));b.setTextColor(primary?0xff1a1007:INK);
      StateListDrawable d=new StateListDrawable();
      d.addState(new int[]{-android.R.attr.state_enabled},shape(0xff29313b,LINE,9));
      d.addState(new int[]{android.R.attr.state_pressed},shape(primary?0xffe46112:0xff35404c,ORANGE,9));
      d.addState(new int[]{},shape(primary?ORANGE:0xff212831,primary?0:LINE,9));b.setBackground(d);return b;
    }
    LinearLayout page(int index){
      ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setClipToPadding(false);
      LinearLayout content=column();content.setPadding(dp(16),dp(12),dp(16),dp(24));sc.addView(content);tabs[index]=sc;return content;
    }
    void tab(int index){
      selected=index;
      for(int i=0;i<tabs.length;i++){tabs[i].setVisibility(i==index?View.VISIBLE:View.GONE);nav[i].setBackground(shape(i==index?ORANGE:BG,0,8));nav[i].setTextColor(i==index?0xff18100a:DIM);}
    }
    void show(String s) { runOnUiThread(()-> {output.setText(s);}); }
    void setDevice(String s,boolean connected){runOnUiThread(()->{status.setText(connected?"● FASTBOOT CONNECTED":"● NOT CONNECTED");status.setTextColor(connected?GREEN:DIM);summary.setText(s);});}
    void busy(boolean b) { runOnUiThread(()->{working=b;scan.setEnabled(!b);folder.setEnabled(!b);recovery.setEnabled(!b);archiveButton.setEnabled(!b);hashButton.setEnabled(!b);adbButton.setEnabled(!b);detailButton.setEnabled(!b);for(Button button:serviceButtons)button.setEnabled(!b);}); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        LinearLayout shell=column();shell.setBackgroundColor(BG);
        LinearLayout banner=column();banner.setPadding(dp(20),dp(16),dp(20),dp(13));banner.setBackground(shape(0xff161c24,0,0));
        TextView brand=label("CRONCH LABS  /  小米",11,ORANGE,true);brand.setLetterSpacing(.17f);add(banner,brand,0);
        add(banner,label("XIAOMI FLASHER",29,INK,true),3);
        add(banner,label("ANDROID TO ANDROID  •  0.7 PREVIEW",11,DIM,true),5);shell.addView(banner);
        FrameLayout area=new FrameLayout(this);
        LinearLayout home=page(0), rom=page(1), flash=page(2), logs=page(3), usb=page(4), adb=page(5), brom=page(6), edl=page(7);
        LinearLayout device=card(home,"DEVICE CONNECTION","Connect your target in fastboot using USB OTG. Root is required on the host.");
        status=label("● NOT CONNECTED",15,DIM,true);add(device,status,12);
        summary=label("Product, slot and mode: not detected",14,INK,false);add(device,summary,8);
        scan=button("Identify device",true);add(device,scan,14);
        detailButton=button("Read partition and slot information",false);add(device,detailButton,8);detailButton.setOnClickListener(v->details());
        LinearLayout actions=card(home,"WORKSPACE","Choose a task below. Device identity is detected, never selected from a fixed model list.");
        Button toRom=button("ROM package inspector",false);add(actions,toRom,10);toRom.setOnClickListener(v->tab(1));
        Button toFlash=button("Recovery image",false);add(actions,toFlash,8);toFlash.setOnClickListener(v->tab(2));
        Button toUsb=button("Chipset & USB diagnostics",false);add(actions,toUsb,8);toUsb.setOnClickListener(v->tab(4));
        Button toBrom=button("MediaTek BROM",false);add(actions,toBrom,8);toBrom.setOnClickListener(v->tab(6));
        Button toEdl=button("Qualcomm EDL",false);add(actions,toEdl,8);toEdl.setOnClickListener(v->tab(7));
        LinearLayout info=card(home,"SESSION","Offline tools. No account required. No bootloader unlock, relock or wipe commands.");
        add(info,label("Built by 炸鸡之王 / crabcakes97",13,DIM,false),10);
        LinearLayout firmware=card(rom,"FASTBOOT ROM","Select the extracted Xiaomi firmware folder. Inspect model checks, referenced images and package sizes without running the vendor script.");
        folder=button("Select ROM folder",true);add(firmware,folder,12);
        archiveButton=button("Inspect ZIP / TGZ directly",true);add(firmware,archiveButton,8);
        hashButton=button("Inspect image and calculate SHA-256",false);add(firmware,hashButton,8);
        cancelInspection=button("Cancel archive scan / hashing",false);cancelInspection.setEnabled(false);add(firmware,cancelInspection,8);
        cancelInspection.setOnClickListener(v->{Thread t=inspector;if(t!=null)t.interrupt();});
        archiveButton.setOnClickListener(v->pickFile(3));
        hashButton.setOnClickListener(v->pickFile(4));
        LinearLayout report=card(rom,"PACKAGE REPORT","Multi-model inspection • read-only");
        romSummary=label("No package selected.",13,INK,false);romSummary.setTextIsSelectable(true);add(report,romSummary,8);
        LinearLayout installer=card(flash,"RECOVERY IMAGE","Experimental: only supported device profiles pass preflight. Bootloader must already be unlocked. Full ROM writes are not enabled.");
        recovery=button("Select recovery image",true);add(installer,recovery,12);
        add(installer,label("The selected file, device identity, dedicated recovery partition and current slot must pass checks before any write.",13,DIM,false),12);
        LinearLayout terminal=card(logs,"SESSION LOG","Read results here. Copy the log to report a problem.");
        output=label("Ready.",12,0xffb8edce,false);output.setTypeface(Typeface.MONOSPACE);output.setTextIsSelectable(true);output.setPadding(dp(12),dp(10),dp(12),dp(10));output.setBackground(shape(0xff090c10,LINE,7));add(terminal,output,10);
        Button copyLog=button("Copy log",false);add(terminal,copyLog,12);
        copyLog.setOnClickListener(v->{ClipboardManager c=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);c.setPrimaryClip(ClipData.newPlainText("Xiaomi Flasher",output.getText()));Toast.makeText(this,"Log copied",Toast.LENGTH_SHORT).show();});
        LinearLayout usbCard=card(usb,"CHIPSET / USB","Read-only USB host scan for Qualcomm, MediaTek and standard Android devices. Does not send commands or load programmers.");
        Button usbScan=button("Scan USB devices",true);add(usbCard,usbScan,12);
        usbSummary=label("No scan yet.",13,INK,false);usbSummary.setTextIsSelectable(true);add(usbCard,usbSummary,12);usbScan.setOnClickListener(v->scanUsb());
        LinearLayout modes=card(usb,"BACKEND STATUS","Fastboot: identify and ROM inspection. Recovery write: supported profiles only.");
        add(modes,label("Qualcomm EDL: detection only. Authorized flashing backend not included.\n\nMediaTek BROM / Preloader: detection only. Authorized flashing backend not included.",13,DIM,false),11);
        LinearLayout adbCard=card(adb,"ADB DIAGNOSTICS","Connect an Android device with USB debugging enabled and approve the authorization prompt on the target. Fixed ADB tools only; reboot requires confirmation.");
        adbButton=button("Read authorized Android device",true);add(adbCard,adbButton,12);
        adbSummary=label("No scan yet.",13,INK,false);adbSummary.setTextIsSelectable(true);add(adbCard,adbSummary,12);
        adbButton.setOnClickListener(v->adbIdentify());
        LinearLayout adbTools=card(adb,"ADB TOOLBOX","Read battery, storage or recent crash logs from your authorized target. Logs may contain private information; review before sharing.");
        adbAction(adbTools,"Battery status",AdbTools.Action.BATTERY);
        adbAction(adbTools,"Storage usage",AdbTools.Action.STORAGE);
        adbAction(adbTools,"Read recent crash log",AdbTools.Action.CRASH_LOG);
        LinearLayout reboot=card(adb,"REBOOT CONTROLS","Confirm the connected device and destination before rebooting.");
        adbAction(reboot,"Reboot system",AdbTools.Action.SYSTEM);
        adbAction(reboot,"Reboot recovery",AdbTools.Action.RECOVERY);
        adbAction(reboot,"Reboot bootloader",AdbTools.Action.BOOTLOADER);
        LinearLayout bCard=card(brom,"MEDIATEK BROM","Stock firmware preparation. Select the manufacturer-provided DA, auth file and scatter manifest. This build does not load or execute the DA.");
        daSummary=label("DA: none selected",13,DIM,false); servicePick(bCard,"Select Download Agent",5,daSummary);
        authSummary=label("Authorization: none selected",13,DIM,false);servicePick(bCard,"Select authorization file",6,authSummary);
        bromSummary=label("Scatter: none selected",13,INK,false);bromSummary.setTextIsSelectable(true);servicePick(bCard,"Review scatter manifest",7,bromSummary);
        LinearLayout check=card(brom,"PACKAGE PREFLIGHT","Review all three supplied inputs before handing them to an authorized MediaTek service tool. File presence is not authorization.");
        bromPreflight=label("DA: missing • Auth: missing • Scatter: missing",13,INK,false);add(check,bromPreflight,8);
        LinearLayout bStatus=card(brom,"ENGINE STATUS","Antumbra-compatible file selection. Device communication backend not included in this preview.");
        Button bScan=button("Detect attached chipset",false);add(bStatus,bScan,12);bScan.setOnClickListener(v->{tab(4);scanUsb();});
        LinearLayout eCard=card(edl,"QUALCOMM EDL","Stock firmware preparation. Review the manufacturer-provided programmer and XML file. No programmer upload or device writes.");
        programmerSummary=label("Programmer: none selected",13,DIM,false);servicePick(eCard,"Select programmer file",8,programmerSummary);
        edlSummary=label("XML: none selected",13,INK,false);edlSummary.setTextIsSelectable(true);servicePick(eCard,"Review rawprogram XML",9,edlSummary);
        LinearLayout diag=card(edl,"SAHARA / FIREHOSE LOG REVIEW","Import a text log from an authorized Qualcomm service session. Offline summary only; no protocol commands, programmer loading or device writes.");
        qualcommLogSummary=label("No log selected.",13,INK,false);qualcommLogSummary.setTextIsSelectable(true);servicePick(diag,"Review existing service log",10,qualcommLogSummary);
        LinearLayout eStatus=card(edl,"ENGINE STATUS","Android USB descriptor inspection and offline service-log review. Qualcomm service flashing backend not yet included.");
        Button eScan=button("Detect attached chipset",false);add(eStatus,eScan,12);eScan.setOnClickListener(v->{tab(4);scanUsb();});
        for(ScrollView sc:tabs)area.addView(sc,new FrameLayout.LayoutParams(-1,-1));shell.addView(area,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bottom=new LinearLayout(this);bottom.setPadding(dp(8),dp(7),dp(8),dp(8));bottom.setBackgroundColor(0xff11161d);
        String[] names={"Home","ROM","Flash","Logs","USB","ADB","BROM","EDL"};
        for(int i=0;i<nav.length;i++){final int x=i;nav[i]=button(names[i],false);nav[i].setTextSize(12);nav[i].setPadding(0,0,0,0);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(65),dp(52));p.setMargins(dp(3),0,dp(3),0);bottom.addView(nav[i],p);nav[i].setOnClickListener(v->tab(x));}
        HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);strip.addView(bottom);shell.addView(strip);setContentView(shell);tab(0);
        scan.setOnClickListener(v->{busy(true);setDevice("Identifying target…",false);new Thread(()->{try { product=null; detect(); } catch(Exception e){setDevice("Identification failed: "+e.getMessage(),false);show("Detection failed: "+e.getMessage());} finally {busy(false);} }).start();});
        folder.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); startActivityForResult(i,1);});
        recovery.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,2);});
    }
    void servicePick(LinearLayout parent,String name,int code,TextView report){
      Button pick=button(name,true);serviceButtons.add(pick);add(parent,pick,12);add(parent,report,8);pick.setOnClickListener(v->pickFile(code));
    }
    void serviceReview(Uri uri,int request){
      TextView report=request==5?daSummary:request==6?authSummary:request==7?bromSummary:request==8?programmerSummary:request==10?qualcommLogSummary:edlSummary;
      busy(true);report.setText("Reading selected file…");
      if(request>=5&&request<=7){bromPresent[request-5]=false;updateBromPreflight();}
      new Thread(()->{try(InputStream in=getContentResolver().openInputStream(uri)){
        if(in==null)throw new IOException("File inaccessible");
        String result=request==7?ServicePackageReview.scatter(in):request==9?ServicePackageReview.xml(in):request==10?QualcommLogReview.inspect(in):ImageReview.inspect(in,null);
        runOnUiThread(()->{report.setText(result);if(request>=5&&request<=7){bromPresent[request-5]=request==7||!result.contains("Bytes: 0\n");updateBromPreflight();}});show(result);
      }catch(Exception e){String s="Inspection stopped: "+e.getMessage();runOnUiThread(()->report.setText(s));show(s);}finally{busy(false);}}).start();
    }
    void updateBromPreflight(){
      bromPreflight.setText("DA: "+(bromPresent[0]?"read":"missing")+" • Auth: "+(bromPresent[1]?"read":"missing")+" • Scatter: "+(bromPresent[2]?"read":"missing")+"\n"+(bromPresent[0]&&bromPresent[1]&&bromPresent[2]?"All three files reviewed. OEM authorization and device compatibility still unverified.":"Select each manufacturer-provided input."));
    }
    void adbAction(LinearLayout parent,String name,AdbTools.Action action){
      Button b=button(name,false);serviceButtons.add(b);add(parent,b,8);b.setOnClickListener(v->runAdbAction(name,action));
    }
    void runAdbAction(String name,AdbTools.Action action){
      busy(true);adbSummary.setText("Checking authorized USB target…");
      new Thread(()->{try{
        String prefix=adbPrefix();AdbTools.Transport t=args->{StringBuilder cmd=new StringBuilder(prefix);for(String a:args)cmd.append(quoteArg(a)).append(" ");return run(cmd.toString());};
        String target=AdbTools.target(t);
        if(action.reboot())runOnUiThread(()->new android.app.AlertDialog.Builder(this).setTitle(name+"?").setMessage("USB target: "+target+". Save your work before confirming.").setNegativeButton("Cancel",(d,w)->busy(false)).setOnCancelListener(d->busy(false)).setPositiveButton("Reboot",(d,w)->new Thread(()->performAdb(t,action,target,name)).start()).show());
        else performAdb(t,action,target,name);
      }catch(Exception e){String msg="ADB stopped: "+e.getMessage();runOnUiThread(()->adbSummary.setText(msg));show(msg);busy(false);}}).start();
    }
    void performAdb(AdbTools.Transport t,AdbTools.Action action,String target,String name){
      try{String out=AdbTools.execute(t,action,target);String msg=name+" command completed. "+(action.reboot()?"Device reboot outcome not verified.\n":"\n")+out;runOnUiThread(()->adbSummary.setText(msg));show(msg);}
      catch(Exception e){String msg="ADB stopped or unconfirmed: "+e.getMessage();runOnUiThread(()->adbSummary.setText(msg));show(msg);}finally{busy(false);}
    }
    void pickFile(int code){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,code);}
    void inspectFile(Uri uri,boolean archive){
      busy(true);cancelInspection.setEnabled(true);romSummary.setText("Reading selected file…");
      inspector=new Thread(()->{
        try(InputStream in=getContentResolver().openInputStream(uri)){
          if(in==null)throw new IOException("Selected file inaccessible");
          final long[] last={0};ArchiveReview.Progress progress=(bytes,entries)->{
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Canceled");
            long now=android.os.SystemClock.elapsedRealtime();if(now-last[0]>500){last[0]=now;runOnUiThread(()->romSummary.setText("Scanning… "+(bytes/(1024*1024))+" MiB • "+entries+" entries"));}};
          String result=archive?ArchiveReview.inspect(in,progress).report(product):ImageReview.inspect(in,progress);
          runOnUiThread(()->romSummary.setText(result));show(result);
        }catch(Exception e){String result="Inspection stopped: "+e.getMessage();runOnUiThread(()->romSummary.setText(result));show(result);}
        finally{inspector=null;runOnUiThread(()->cancelInspection.setEnabled(false));busy(false);}
      });inspector.start();
    }
    void details(){
      busy(true);tab(3);show("Reading device information…");new Thread(()->{try{
        RecoveryPlan.Transport t=adapter(installTransport());String serial=RecoveryPlan.serial(t);
        StringBuilder b=new StringBuilder("FASTBOOT — READ ONLY\n");
        for(String v:new String[]{"product","current-slot","slot-count","is-userspace","unlocked","max-download-size","has-slot:recovery","partition-size:recovery_a","partition-size:recovery_b","partition-size:super"}){
          try{b.append(v).append(": ").append(RecoveryPlan.var(t,serial,v)).append("\n");}catch(Exception e){b.append(v).append(": unavailable\n");}}
        show(b.toString());
      }catch(Exception e){show("Read-only diagnostics failed: "+e.getMessage());}finally{busy(false);}}).start();
    }
    String adbPrefix()throws Exception{
      File dir=new File(getFilesDir(),"fb");dir.mkdirs();File bin=new File(dir,"adb");copy("adb",bin);
      File libs=new File(dir,"lib");libs.mkdirs();for(String name:getAssets().list("lib"))copy("lib/"+name,new File(libs,name));
      if(!bin.setExecutable(true,false))throw new IOException("Cannot mark adb executable");
      File home=new File(getFilesDir(),"adb-home");home.mkdirs();
      return "HOME="+quote(home)+" ADB_VENDOR_KEYS="+quote(new File(home,".android"))+" LD_LIBRARY_PATH="+quote(libs)+" "+quote(bin)+" -P 5038 ";
    }
    void adbIdentify(){
      busy(true);adbSummary.setText("Checking ADB authorization…");new Thread(()->{
        try{
          String prefix=adbPrefix();String list=run(prefix+"devices -l");
          StringBuilder result=new StringBuilder("ADB devices\n"+list);
          List<String> connected=new ArrayList<>();
          for(String line:list.split("\\R")){
            Matcher m=Pattern.compile("^([A-Za-z0-9_.-]+)\\s+device(?:\\s+.*)?$").matcher(line.trim());if(m.matches()&&line.contains(" usb:"))connected.add(m.group(1));}
          if(connected.size()==1){String serial=quoteArg(connected.get(0));for(String key:new String[]{"ro.product.model","ro.product.device","ro.build.version.release","ro.build.version.incremental"}){
            try{result.append(key).append(": ").append(run(prefix+"-s "+serial+" shell getprop "+key).trim()).append("\n");}catch(Exception e){result.append(key).append(": unavailable\n");}
          }}else result.append("\nConnect exactly one authorized USB device to read its properties.");
          String message=result.toString();runOnUiThread(()->adbSummary.setText(message));show(message);
        }catch(Exception e){String message="ADB failed: "+e.getMessage();runOnUiThread(()->adbSummary.setText(message));show(message);}
        finally{busy(false);}
      }).start();
    }
    void scanUsb(){
      try{
        UsbManager manager=(UsbManager)getSystemService(Context.USB_SERVICE);
        if(manager==null){usbSummary.setText("Android USB host service unavailable.");return;}
        Map<String,UsbDevice> devices=manager.getDeviceList();
        StringBuilder r=new StringBuilder("USB devices: "+devices.size()+"\n");
        for(UsbDevice d:devices.values()){
          boolean fb=false;
          for(int i=0;i<d.getInterfaceCount();i++){UsbInterface f=d.getInterface(i);if(f.getInterfaceClass()==255&&f.getInterfaceSubclass()==66&&f.getInterfaceProtocol()==3)fb=true;}
          r.append(String.format(Locale.ROOT,"\n%04x:%04x  %s\n",d.getVendorId(),d.getProductId(),UsbModes.classify(d.getVendorId(),d.getProductId(),fb)));
          r.append("App USB permission: ").append(manager.hasPermission(d)?"granted":"not granted").append("\n");
          if(d.getVendorId()==0x05c6){
            int bulkIn=0,bulkOut=0;
            for(int i=0;i<d.getInterfaceCount();i++){UsbInterface f=d.getInterface(i);
              for(int j=0;j<f.getEndpointCount();j++){UsbEndpoint e=f.getEndpoint(j);
                if(e.getType()==UsbConstants.USB_ENDPOINT_XFER_BULK){if(e.getDirection()==UsbConstants.USB_DIR_IN)bulkIn++;else if(e.getDirection()==UsbConstants.USB_DIR_OUT)bulkOut++;}
              }
            }
            r.append("USB interfaces: ").append(d.getInterfaceCount()).append("; bulk IN: ").append(bulkIn).append("; bulk OUT: ").append(bulkOut).append("\n");
            r.append("Descriptors only; Sahara handshake and authorization not verified.\n");
          }
        }
        r.append("\nDescriptor-based identification only. No device opened and no write performed.");
        usbSummary.setText(r.toString());show(r.toString());
      }catch(Exception e){usbSummary.setText("USB scan failed: "+e.getMessage());show("USB scan failed: "+e.getMessage());}
    }
    static String quote(File f) { return "'"+f.getAbsolutePath().replace("'","'\\''")+"'"; }
    void copy(String asset,File dest) throws IOException {
        try(InputStream in=getAssets().open(asset);OutputStream out=new FileOutputStream(dest)){byte[] buf=new byte[65536]; for(int n;(n=in.read(buf))!=-1;)out.write(buf,0,n);}
    }
    String installTransport() throws Exception {
        File dir=new File(getFilesDir(),"fb"); dir.mkdirs();
        File bin=new File(dir,"fastboot"); copy("fastboot",bin);
        File libs=new File(dir,"lib"); libs.mkdirs();
        for(String name:getAssets().list("lib")) copy("lib/"+name,new File(libs,name));
        if(!bin.setExecutable(true,false)) throw new IOException("Cannot mark fastboot executable");
        String prefix="LD_LIBRARY_PATH="+quote(libs)+" "+quote(bin)+" ";
        return prefix;
    }
    void detect() throws Exception {
        String prefix=installTransport();
        String devices=run(prefix+"devices");
        if(devices.trim().isEmpty()) {setDevice("No fastboot device detected.",false);show("No fastboot device detected.");return;}
        Matcher d=Pattern.compile("(?m)^([A-Za-z0-9_.:-]+)\\s+fastboot\\s*$").matcher(devices);
        if(!d.find())throw new IOException("No unambiguous fastboot serial");
        String serial=d.group(1);
        if(d.find())throw new IOException("Multiple fastboot devices; disconnect others");
        String response=run(prefix+"-s "+serial+" getvar product");
        Matcher p=Pattern.compile("(?m)^\\s*(?:\\(bootloader\\)\\s*)?product:\\s*([a-z0-9_]+)\\s*$").matcher(response);
        if(!p.find())throw new IOException("Product not returned: "+response);
        product=p.group(1);
        String slot="unknown", mode="unknown";
        try {slot=RecoveryPlan.var(adapter(prefix),serial,"current-slot");} catch(Exception ignored){}
        try {String value=RecoveryPlan.var(adapter(prefix),serial,"is-userspace");mode=value.equals("yes")?"fastbootd":value.equals("no")?"bootloader":"unknown";} catch(Exception ignored){}
        String info="Product: "+product+"\nSlot: "+slot+"\nMode: "+mode;
        setDevice(info,true);show(info+"\nRead-only scan. Compatibility not verified.");
    }
    String run(String cmd)throws Exception {return run(cmd,20);}
    String run(String cmd,int timeout)throws Exception {
        Process p=new ProcessBuilder("su","-c",cmd).redirectErrorStream(true).start();
        ByteArrayOutputStream result=new ByteArrayOutputStream();
        Thread reader=new Thread(()->{try(InputStream in=p.getInputStream()){byte[] b=new byte[4096];for(int n;(n=in.read(b))!=-1;){if(result.size()+n>1024*1024){p.destroyForcibly();break;}result.write(b,0,n);}}catch(IOException ignored){}});
        reader.start();
        if(!p.waitFor(timeout,java.util.concurrent.TimeUnit.SECONDS)){p.destroyForcibly();reader.join(2000);throw new IOException("Fastboot timed out");}
        reader.join(2000);
        if(reader.isAlive() || p.exitValue()!=0) throw new IOException("Fastboot command failed: "+result.toString("UTF-8"));
        return result.toString("UTF-8");
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        if(req>=5&&req<=10){tab(req<=7?6:7);serviceReview(data.getData(),req);return;}
        if(req==2){tab(3);prepareRecovery(data.getData());return;}
        if(req==3||req==4){tab(1);inspectFile(data.getData(),req==3);return;}
        if(req!=1)return;
        Uri tree=data.getData(); busy(true); new Thread(()->{try{review(tree);}catch(Exception e){String err="Review failed: "+e.getMessage();runOnUiThread(()->romSummary.setText(err));show(err);}finally{busy(false);}}).start();
    }
    static String quoteArg(String value){return "'"+value.replace("'","'\\''")+"'";}
    RecoveryPlan.Transport adapter(String prefix){
        return args->{StringBuilder cmd=new StringBuilder(prefix);for(String a:args)cmd.append(quoteArg(a)).append(" ");return run(cmd.toString(),Arrays.asList(args).contains("flash")?300:20);};
    }
    void prepareRecovery(Uri uri){
        busy(true); new Thread(()->{File f=null;try{
            f=File.createTempFile("recovery-", ".img", getCacheDir());
            try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(f)){
                if(in==null)throw new IOException("Image inaccessible");
                byte[] b=new byte[65536]; long size=0; for(int n;(n=in.read(b))!=-1;){size+=n;if(size>RecoveryPlan.SIZE)throw new IOException("Image exceeds 100 MiB");out.write(b,0,n);}
            }
            final File staged=f; final RecoveryPlan.Transport t=adapter(installTransport());
            final RecoveryPlan p=RecoveryPlan.inspect(t,staged);
            runOnUiThread(()->{
                android.app.AlertDialog dlg=new android.app.AlertDialog.Builder(this)
                    .setTitle("Overwrite recovery_"+p.slot+"?")
                    .setMessage("Detected target, serial "+p.serial+"\nExisting recovery on this slot will be replaced. Other slot untouched. Image SHA-256:\n"+p.hash+"\nOnly continue if you verified this image is intended for your exact device/firmware, own the phone, and have a backup. A wrong image can fail to boot. Experimental; no automatic reboot, no data wipe. This does not verify OEM authenticity.")
                    .setNegativeButton("Cancel",(d,w)->{staged.delete();busy(false);})
                    .setPositiveButton("I verified image; flash recovery",(d,w)->new Thread(()->{try{show("Flashing recovery_"+p.slot+"; keep USB connected. Do not unplug or reboot.");String log=p.execute(t);show("Fastboot completed. Phone boot not verified.\n"+log);}catch(Exception e){show("Flash stopped or unconfirmed. Do not assume success.\n"+e.getMessage());}finally{staged.delete();busy(false);}}).start())
                    .create();dlg.setCancelable(false);dlg.show();
            });
        }catch(Exception e){if(f!=null)f.delete();show("Recovery preflight refused: "+e.getMessage());busy(false);}}).start();
    }
    static final String[] COLS={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE};
    Cursor children(Uri tree,String id){return getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree,id),COLS,null,null,null);}
    void review(Uri tree)throws Exception {
        String root=DocumentsContract.getTreeDocumentId(tree), imageDir=null, script=null; boolean duplicate=false;
        try(Cursor c=children(tree,root)){
            if(c==null)throw new IOException("Cannot list selected folder");
            while(c.moveToNext()){
                String name=c.getString(1);
                if(name.equals("images")&&DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2))){if(imageDir!=null)duplicate=true;imageDir=c.getString(0);}
                if(name.equals("flash_all.bat")){if(script!=null)duplicate=true;script=c.getString(0);}
            }
        }
        if(duplicate||imageDir==null||script==null)throw new IOException("Select the extracted ROM folder containing one images/ and flash_all.bat. Do not select a lock script.");
        Map<String,Long> files=new HashMap<>();
        try(Cursor c=children(tree,imageDir)){if(c==null)throw new IOException("Cannot list images"); while(c.moveToNext()){if(DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2)))continue; if(files.put(c.getString(1),c.isNull(3)?-1L:c.getLong(3))!=null)throw new IOException("Duplicate image filename");}}
        Uri doc=DocumentsContract.buildDocumentUriUsingTree(tree,script);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(InputStream in=getContentResolver().openInputStream(doc)){
            if(in==null)throw new IOException("Script inaccessible");
            byte[] b=new byte[4096];for(int n;(n=in.read(b))!=-1;){if(bytes.size()+n>1024*1024)throw new IOException("Script too large");bytes.write(b,0,n);}
        }
        String plan=RomPlan.inspect(bytes.toString("UTF-8"),files,product);
        runOnUiThread(()->romSummary.setText(plan));show(plan);
    }
}
