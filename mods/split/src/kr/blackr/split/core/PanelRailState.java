/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/** Independent rail control while the stock split panel remains open. */
public final class PanelRailState {
    private int splitState=-1;
    private boolean panelRailOpen;


    public void onSplitState(int next) {
        if ((next!=0 && next!=1) || next==splitState) return;
        splitState=next;
        // Opening a new split session starts with its configured rail visible.
        panelRailOpen=next==1;
    }

    public void togglePanelRail() {
        if (splitState==1) panelRailOpen=!panelRailOpen;
    }

    public boolean showPanelRail(boolean available) {
        return available && splitState==1 && panelRailOpen;
    }
}
