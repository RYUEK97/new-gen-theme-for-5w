/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

/**
 * Voice recognition away from the map, with the split open. On VR_ACTIVITY_BEGIN the stock split empties its third for the
 * stock voice screen; the custom look draws only a pill at the top, so that third stayed dark until voice was over. While
 * the pill is up the messages are kept back and the card stays. They go to the stock split, in their order, as soon as
 * one of the stock voice screens (a list, "이 장소로 안내할까요?") needs the place. When voice ends before that, the stock split
 * never hears of it. On the map the split folds instead (VoiceFold). Decisions only, no Android; VoiceSplitGate keeps the messages.
 */
final class VoiceHold {
    enum Look { NOTHING, GIVE, DROP }
    /**
     * Without word from the voice app: a voice screen that never shows the pill gets the place after PILL_MS, one whose pill went
     * away after BARE_MS. Voice that has left the front for BARE_MS, or never came there within SCREEN_MS, is over.
     */
    static final long PILL_MS=6000,BARE_MS=1200,SCREEN_MS=10000;
    private boolean told,holding,dropped,seen,pill;
    private long since,bareSince,goneSince;
    boolean holding(){return holding;}
    /** VR_START. True: keep it back. may: away from the map, our card is up and nobody else needs the split. */
    boolean start(long now,boolean may){
        holding=may && !told;dropped=false;
        if(holding){since=now;seen=pill=false;bareSince=goneSince=0;}else told=true;
        return holding;
    }
    /** VR_ACTIVITY_BEGIN. True: keep it back too. The old kind of voice opens a page inside the split and gets everything now. */
    boolean begin(boolean nextGen){
        if(holding && nextGen)return true;
        holding=false;told=true;return false;
    }
    /** VR_FINISH. True: the stock split knows nothing of this voice session, so it need not hear of its end. */
    boolean finish(){
        boolean unknown=!told && (holding || dropped);
        told=holding=dropped=false;return unknown;
    }
    /** A stock voice screen is up. True: hand over what was kept. */
    boolean give(){
        if(!holding)return false;
        holding=false;told=true;return true;
    }
    /**
     * The last word of the settings app about the pill. When the voice app has said that one of its own screens is up, an answer
     * asked for before that, or right behind it, still speaks of the pill: for a second the split came back over the list.
     * @param told when the voice app said so, 0: never
     */
    static boolean pillUp(boolean said,long askedAt,long told){return said && (told==0 || askedAt-told>=PILL_GONE_MS);}
    static final long PILL_GONE_MS=500;
    /** What is in front, as asked at the time at. */
    Look look(long at,boolean voice,boolean pillUp){
        if(!holding || at<since)return Look.NOTHING;
        if(!voice){
            bareSince=0;
            if(goneSince==0)goneSince=at;
            if(at-(seen?goneSince:since)<(seen?BARE_MS:SCREEN_MS))return Look.NOTHING;
            holding=false;dropped=true;return Look.DROP;
        }
        seen=true;goneSince=0;
        if(pillUp){pill=true;bareSince=0;return Look.NOTHING;}
        if(bareSince==0)bareSince=at;
        return at-bareSince>=(pill?BARE_MS:PILL_MS) && give()?Look.GIVE:Look.NOTHING;
    }
}
