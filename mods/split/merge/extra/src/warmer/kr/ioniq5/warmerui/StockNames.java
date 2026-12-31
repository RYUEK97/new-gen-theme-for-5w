/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

/**
 * What differs between the builds of HKMC_Climate this mod was compared with: short names in ClimateManager and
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
    /** The setters of driver seat, passenger seat and wheel, the names of the climate page's activities, and the id of what the page shows. */
    private final String[] set,pages;public final int pageBg;
    /** The program lacks the permission for windows over the others. */
    public final boolean plainWindow;
    /** The car says it has no climate page to be touched (supportFrontClimateControl) and opens one that only shows. Its climate unit
     *  obeys the same commands all the same. It has neither DRIVER ONLY nor HEAT. */
    public final boolean onlyShows;
    private static final String SET="bJ bK bL",PAGE="NewClimateControl";
    private StockNames(String firmware,String apk,String odex,String self,String open,String descending,String front,String rear,String page,
            int mainBg,int popupBg,int wheelButton,int frontLabel,int bottomButton,String set,String pages,int pageBg){
        this.firmware=firmware;this.apk=apk;this.odex=odex;this.self=self;this.open=open;this.descending=descending;
        this.front=front.split(" ");this.rear=rear.split(" ");this.page=page.split(" ");
        this.mainBg=mainBg;this.popupBg=popupBg;this.wheelButton=wheelButton;this.frontLabel=frontLabel;this.bottomButton=bottomButton;
        this.set=set.split(" ");this.pages=pages.split(" ");this.pageBg=pageBg;plainWindow=popupBg==0;onlyShows=popupBg==0;
    }
    public String[] front(){return front.clone();}
    public String[] rear(){return rear.clone();}
    public String[] page(){return page.clone();}
    public String[] set(){return set.clone();}
    /** Is this class of the stock program (its name without the package) the climate page? */
    public boolean isPage(String activity){for(String p:pages)if(p.equals(activity))return true;return false;}

    static final StockNames[] ALL={
        new StockNames("260902","09e68a1d6369824d80128a980fe00222c8ef25cdcae9db53c8dc7e13ff55167a","03d71240cebdd857c4ff0045e24ac61ee03a6c78d29103690a3f75752d2f94a6",
            "bl","mD","ni","mH mI mJ mK mT mU mV","mN mO mP mQ",
            "kk kr kg ke kf ki ls lw my ln "+"jZ jP kD kO kP lp lx ly "+"jX jS jT jU jV",0x7f060134,0x7f0203d0,0x7f0601a3,0x7f060241,0x7f0203da,SET,PAGE,0x7f060134),
        new StockNames("261103","e6f35aa703b213864b24dfcc49f44eb64738a41ee1003e0d05a6e041409d67b2","0cb6153f46462662dba5e0676102ff7f45194a154ce9dfd1a3a14d0db1e0f90c",
            "bn","mJ","no","mN mO mP mQ mZ na nb","mT mU mV mW",
            "kq kx km kk kl ko ly lC mE lt "+"kf jV kJ kU kV lv lD lE "+"kd jY jZ ka kb",0x7f060135,0x7f0203d4,0x7f0601a4,0x7f060242,0x7f0203de,SET,PAGE,0x7f060135),
        // Kia K7 Premier (YGPE, 260902), another build of the program. It never opens the popup (its opener lp needs lR(), which
        // is false there), so the four ids after mainBg are not used. The page is InteriorClimateNew where jY() says so.
        new StockNames("260902 YGPE","1dd5a1689b60a8462a8c67f196ca064dff8d22dad45b755196f07e77a7728326","52df409e4646951564837a9b3c8e22e18e48b5ddc1c4f96cf1ede81b3c3c246c",
            "bk","lp","lT","ls lt lu lv lE lF lG","ly lz lA lB",
            "iX je iT iR iS iV kd kh lj jY "+"iM iC jq jB jC ka ki kj "+"iK iF iG iH iI",0x7f06012c,0,0x7f060047,0,0,"bG bH bI","InteriorClimateNew InteriorClimate",0x7f0600a7)};
    private static volatile StockNames chosen=ALL[0];
    /** True when both files belong to one known build; its names are used from then on. */
    public static boolean choose(String apk,String odex){
        for(StockNames n:ALL)if(n.apk.equals(apk)&&n.odex.equals(odex)){chosen=n;return true;}
        return false;
    }
    public static StockNames now(){return chosen;}
}
