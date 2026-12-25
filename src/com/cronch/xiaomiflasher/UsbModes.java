package com.cronch.xiaomiflasher;
final class UsbModes {
    static String classify(int vendor,int product,boolean fastbootInterface) {
        if(fastbootInterface)return "Android fastboot interface";
        if(vendor==0x05c6 && product==0x9008)return "Qualcomm EDL candidate";
        if(vendor==0x0e8d && product==0x0003)return "MediaTek BROM candidate";
        if(vendor==0x0e8d && product==0x2000)return "MediaTek preloader candidate";
        if(vendor==0x05c6)return "Qualcomm vendor (mode unconfirmed)";
        if(vendor==0x0e8d)return "MediaTek vendor (mode unconfirmed)";
        return "Unclassified USB device";
    }
    public static void main(String[] args) {
        if(!classify(0x05c6,0x9008,false).equals("Qualcomm EDL candidate") ||
           !classify(0x0e8d,0x0003,false).equals("MediaTek BROM candidate") ||
           !classify(0x0e8d,0x2000,false).equals("MediaTek preloader candidate") ||
           !classify(0,0,true).equals("Android fastboot interface") ||
           !classify(0x1234,0x9008,false).equals("Unclassified USB device"))throw new AssertionError();
        System.out.println("PASS: descriptor classification (simulated)");
    }
}
