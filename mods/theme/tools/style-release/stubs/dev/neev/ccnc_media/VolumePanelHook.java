package dev.neev.ccnc_media;
/** Stand-in for the base module's volume window: only what VolumeBand reads. Not shipped. */
final class VolumePanelHook {
    static final class Panel extends android.view.View {
        final android.graphics.Paint paint=new android.graphics.Paint(3);int value,min,max;boolean muted;String label;
        Panel(android.content.Context c){super(c);}
    }
}
