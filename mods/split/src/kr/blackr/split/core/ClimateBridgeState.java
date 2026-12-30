/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/** Transient state exchange between the climate service and the split panel. */
public final class ClimateBridgeState {
    private static final long MAX_AGE_MS = 2000;
    private long session, updatedAt, commandSequence;
    private int[] snapshot;
    /** What waits for the climate program: of the four seats, the wheel and the popup the newest each. */
    private final int[] commands=new int[6];
    private final long[] commandAt=new long[6];
    private long hostAt, panelSequence, panelRequest, panelRequestedAt;
    private boolean hostAvailable, hostOpens, panelWanted, panelShown, panelClosed, panelFailed;

    public void publish(long now, long sourceSession, int[] state) {
        if (sourceSession <= 0 || state == null || state.length != 12) {
            clear();
            return;
        }
        if (session != sourceSession) {
            java.util.Arrays.fill(commands,0);
            if(session!=0){panelWanted=false;panelClosed=true;panelShown=false;}
        }
        session = sourceSession;
        updatedAt = now;
        snapshot = state.clone();
    }

    public int[] snapshot(long now) {
        return fresh(now) ? snapshot.clone() : null;
    }
    public void retire(long sourceSession) { if(sourceSession>0&&session==sourceSession)clear(); }

    public long session(long now) {
        return fresh(now) ? session : 0;
    }

    /** Commands (ClimateWishes.press(), or 10 for the popup) are accepted only against the session the panel displayed. */
    public long enqueue(long now, long expectedSession, int command) {
        int action = command & 255, target = command >> 8;
        if (!fresh(now) || expectedSession != session || action < 1 || action > 10) return 0;
        if (action == 10 ? target != 0 : action == 9 ? target < 1 || target > 2 : target < 2 || target > 8) return 0;
        int place = action == 10 ? 5 : (action - 1) / 2;
        commands[place] = command;
        commandAt[place] = now;
        return ++commandSequence;
    }

    /** The next one, 0 for none. Consume once so a lost response cannot repeat a vehicle command. */
    public int take(long now, long expectedSession) {
        if (expectedSession != session) return 0;
        for (int i = 0; i < commands.length; i++) {
            int command = commands[i];
            commands[i] = 0;
            if (command != 0 && fresh(now) && now >= commandAt[i] && now - commandAt[i] <= MAX_AGE_MS) return command;
        }
        return 0;
    }

    public void host(long now, boolean available, long shownRequest) {host(now,available,true,shownRequest,0);}

    /**
     * What the split process says. opens: the card could come up on the screen in front right now (the split is open or its
     * handle is there); refusedRequest: a request it took but could not show.
     */
    public void host(long now, boolean available, boolean opens, long shownRequest, long refusedRequest) {
        hostAt=now;hostAvailable=available;hostOpens=opens;
        if(panelRequest==0)return;
        if(refusedRequest==panelRequest&&panelWanted&&!panelShown){panelFailed=true;panelWanted=false;}
        if(shownRequest==panelRequest&&panelWanted)panelShown=true;
        else if(shownRequest==0&&panelShown){panelShown=false;panelClosed=true;panelWanted=false;}
        else if(!panelWanted&&shownRequest==0){panelClosed=true;panelShown=false;}
    }

    /** The card before is on its way in or out, and with it the split: what the screen allows shows when that is done. */
    private boolean cardMoving() {return panelWanted||(panelRequest!=0&&!panelClosed);}
    /** Whether a request made now can end in a card. False leaves the stock popup alone. */
    public boolean canOpen(long now) {
        return fresh(now)&&hostAvailable&&(hostOpens||cardMoving())&&hostAt>0&&now>=hostAt&&now-hostAt<=MAX_AGE_MS;
    }
    /** A card could open, but the one before it is still leaving: ask again in a moment. */
    public boolean busy(long now) {return canOpen(now)&&cardMoving();}

    public long openPanel(long now) {
        if(!canOpen(now)||cardMoving())return 0;
        // From the clock, so that a number the split process already answered does not come again after this process restarted.
        panelRequest=panelSequence=Math.max(panelSequence+1,now);panelRequestedAt=now;panelWanted=true;panelShown=false;panelClosed=false;panelFailed=false;
        return panelRequest;
    }

    public void closePanel(long request) {
        if(request>0&&request==panelRequest)panelWanted=false;
    }

    public long panelRequest(long now) {
        if(panelRequest==0)return 0;
        if(panelWanted&&!panelShown&&(now<panelRequestedAt||now-panelRequestedAt>5000))panelWanted=false;
        return panelRequest;
    }
    public boolean panelWanted(long now) {return panelRequest(now)>0&&panelWanted;}
    public boolean panelShown(long now,long request) {
        return request>0&&request==panelRequest&&panelShown&&hostAvailable&&hostAt>0&&now>=hostAt&&now-hostAt<=MAX_AGE_MS;
    }
    public boolean panelClosed(long request) {return request>0&&request==panelRequest&&panelClosed;}
    /** It never came up: the stock popup takes over. (A card that was shown and closed is only panelClosed.) */
    public boolean panelFailed(long request) {return request>0&&request==panelRequest&&panelFailed;}

    private boolean fresh(long now) {
        return session > 0 && snapshot != null && updatedAt > 0
                && now >= updatedAt && now - updatedAt <= MAX_AGE_MS;
    }

    private void clear() {
        session = 0;
        updatedAt = 0;
        snapshot = null;
        java.util.Arrays.fill(commands,0);
        panelWanted = false;
        panelClosed = true;
        panelShown = false;
    }
}
