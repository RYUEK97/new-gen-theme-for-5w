/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;






final class TopBandRule {
    static final int GROUND=0xff10171f,LINE=0xff232931,INK=0xffd1d1d1;
    static final float PRESSED=.6f;
    /** Of a picture: nothing to do, one grey colour (it becomes INK exactly), several colours (dark becomes light, the hue stays). */
    static final int LEAVE=0,PLAIN=1,MIXED=2;
    private TopBandRule(){}

    private static int light(int c){return ((c>>16&255)*299+(c>>8&255)*587+(c&255)*114)/1000;}
    private static int colour(int c){int r=c>>16&255,g=c>>8&255,b=c&255;return Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));}
    /**
     * Letters: the stock's greys (dark by day, light at night, lighter or darker when pressed or off) all become INK, the
     * stock's part of opacity kept; a colour that says something (the air's number) stays, and so do letters nobody sees.
     */
    static int letters(int c){
        if(c>>>24==0||colour(c)>56)return c;
        return c&0xff000000|INK&0xffffff;
    }






    static int picture(int[] pixels){
        long sum=0;int n=0,grey=0,low=255,high=0,most=0;
        for(int p:pixels){
            if(p>>>24<64)continue;
            int k=colour(p);n++;most=Math.max(most,k);
            if(k<=40){int l=light(p);sum+=l;grey++;if(l<low)low=l;if(l>high)high=l;}
        }
        if(n==0||grey*10<n)return LEAVE;
        if(most<=40&&high-low<=70)return PLAIN;   // one grey, the dark one of the day or the light one of the night
        return sum/grey>=140?LEAVE:MIXED;
    }
    /** For MIXED: dark becomes INK and light dark, a colour keeps its hue (the blue of Bluetooth stays blue). */
    static float[] turned(){
        int i=INK>>16&255;
        return new float[]{.41f,-1.02f,-.10f,0,i, -.32f,-.33f,-.11f,0,i, -.33f,-1.12f,.67f,0,i, 0,0,0,1,0};
    }
}
