/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

/** Fixed messages only; never interpolates device names or identifiers. */
final class BluetoothNoticeMessage {
    enum Kind { AUDIO, HANDS_FREE, DEVICE, COMBINED }
    static Kind kind(String raw) {
        if ("AUDIO".equals(raw)) return Kind.AUDIO;
        if ("HANDS_FREE".equals(raw)) return Kind.HANDS_FREE;
        if ("COMBINED".equals(raw)) return Kind.COMBINED;
        return Kind.DEVICE;
    }
    static String text(Kind kind, boolean connected) {
        if (kind==Kind.AUDIO) return connected ? "블루투스 오디오가 연결되었습니다." : "블루투스 오디오 연결이 해제되었습니다.";
        if (kind==Kind.HANDS_FREE) return connected ? "블루투스 핸즈프리가 연결되었습니다." : "블루투스 핸즈프리 연결이 해제되었습니다.";
        if (kind==Kind.COMBINED) return connected ? "핸즈프리와 블루투스 오디오가 연결되었습니다." : "핸즈프리와 블루투스 오디오 연결이 해제되었습니다.";
        return connected ? "블루투스 기기가 연결되었습니다." : "블루투스 기기 연결이 해제되었습니다.";
    }
    private BluetoothNoticeMessage() {}
}
