/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.media;

import android.graphics.Bitmap;
import java.lang.reflect.Field;
import kr.blackr.split.hook.StockShape;
import splitmedia.MediaSnapshot;

/** Reads the stock panel's current track on its UI thread, including on first selection. */
final class BluetoothPanelState {
    private final Field home, view, title, artist, playback, position, duration, artwork;

    BluetoothPanelState(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> host = Class.forName("com.mobis.splitscreen.right.SplitScreenHome", false, loader);
        Class<?> panel = StockShape.get("bt-panel", loader);
        home = StockShape.self(host);
        if (panel == null || home == null) throw new ClassNotFoundException("stock Bluetooth panel");
        view = field(host, name(loader, "home"), panel);
        title = field(panel, "mSongName", String.class);
        artist = field(panel, "mArtist", String.class);
        playback = field(panel, name(loader, "playback"), int.class);
        position = field(panel, name(loader, "position"), long.class);
        duration = field(panel, name(loader, "duration"), long.class);
        artwork = field(panel, name(loader, "picture"), Bitmap.class);
    }

    private static String name(ClassLoader loader, String what) {
        return StockShape.name("bt-panel", loader, what);
    }

    private static Field field(Class<?> owner, String name, Class<?> type) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        if (field.getType() != type) throw new NoSuchFieldException(name);
        field.setAccessible(true);
        return field;
    }

    void read(BluetoothMediaController.Listener listener, String callbackTitle) throws IllegalAccessException {
        Object host = home.get(null);
        Object panel = host == null ? null : view.get(host);
        if (panel == null) return;
        String song = (String) title.get(panel);
        if (song == null || song.trim().isEmpty() || (callbackTitle != null && !callbackTitle.equals(song))) return;
        int play = playback.getInt(panel);
        MediaSnapshot state = new MediaSnapshot(54, song, (String) artist.get(panel),
                play == 1 ? MediaSnapshot.Playback.PLAYING : play == 0 ? MediaSnapshot.Playback.PAUSED : MediaSnapshot.Playback.UNKNOWN,
                position.getLong(panel), duration.getLong(panel), 0);
        listener.onMedia(state);
        Bitmap image = (Bitmap) artwork.get(panel);
        if (image != null && !image.isRecycled() && image.getWidth() <= 2048 && image.getHeight() <= 2048)
            listener.onBluetoothArtwork(state.title, image);
    }
}
