/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

/**
 * What differs between the two builds of HKMC_Climate this mod was compared with: short names in ClimateManager and
 * resource ids. WarmerHook chooses one by the hashes of both files before it hooks anything. The old names exist in the
 * new file too, with other meanings, so nothing may use them there.
 */
public final class StockNames {
    /** The firmware, and the SHA-256 of HKMC_Climate.apk and HKMC_Climate.odex. */
    public final String firmware,apk,odex;
    /** The one manager, the method that opens the popup, and the one that says the levels go down. */
    public final String self,open,descending;
    /** Seat options and states in front with the three wheel values, and the four of the rear seats, in the order of IUSMService. */
    private final String[] front,rear;
    /** What the climate screen reads (ClimatePort), in this order: ten that say yes or no, eight whole numbers, five temperatures. */
    private final String[] page;
    public final int mainBg,popupBg,wheelButton,frontLabel,bottomButton;
    private StockNames(String firmware,String apk,String odex,String self,String open,String descending,String front,String rear,String page,
            int mainBg,int popupBg,int wheelButton,int frontLabel,int bottomButton){
        this.firmware=firmware;this.apk=apk;this.odex=odex;this.self=self;this.open=open;this.descending=descending;
        this.front=front.split(" ");this.rear=rear.split(" ");this.page=page.split(" ");
        this.mainBg=mainBg;this.popupBg=popupBg;this.wheelButton=wheelButton;this.frontLabel=frontLabel;this.bottomButton=bottomButton;
    }
    public String[] front(){return front.clone();}
    public String[] rear(){return rear.clone();}
    public String[] page(){return page.clone();}

    static final StockNames[] ALL={
        new StockNames("260902","09e68a1d6369824d80128a980fe00222c8ef25cdcae9db53c8dc7e13ff55167a","03d71240cebdd857c4ff0045e24ac61ee03a6c78d29103690a3f75752d2f94a6",
            "bl","mD","ni","mH mI mJ mK mT mU mV","mN mO mP mQ",
            "kk kr kg ke kf ki ls lw my ln "+"jZ jP kD kO kP lp lx ly "+"jX jS jT jU jV",0x7f060134,0x7f0203d0,0x7f0601a3,0x7f060241,0x7f0203da),
        new StockNames("261103","e6f35aa703b213864b24dfcc49f44eb64738a41ee1003e0d05a6e041409d67b2","0cb6153f46462662dba5e0676102ff7f45194a154ce9dfd1a3a14d0db1e0f90c",
            "bn","mJ","no","mN mO mP mQ mZ na nb","mT mU mV mW",
            "kq kx km kk kl ko ly lC mE lt "+"kf jV kJ kU kV lv lD lE "+"kd jY jZ ka kb",0x7f060135,0x7f0203d4,0x7f0601a4,0x7f060242,0x7f0203de)};
    private static volatile StockNames chosen=ALL[0];
    /** True when both files belong to one known build; its names are used from then on. */
    public static boolean choose(String apk,String odex){
        for(StockNames n:ALL)if(n.apk.equals(apk)&&n.odex.equals(odex)){chosen=n;return true;}
        return false;
    }
    public static StockNames now(){return chosen;}
}
