/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.voice;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;





public final class VoiceAnswerCard extends LinearLayout {
    private final TextView title,subtitle,body,footer;private final ImageView image;private final android.widget.FrameLayout pictureTile;
    private final int ink,muted;

    public VoiceAnswerCard(Context context,int surface){
        super(context);
        setOrientation(VERTICAL);setBackgroundColor(surface);setPadding(28,22,28,18);setClickable(true);
        boolean light=Color.red(surface)*299+Color.green(surface)*587+Color.blue(surface)*114>145000;
        ink=light?0xff162027:0xfff1f8f8;muted=(ink&0x00ffffff)|0xa8000000;
        title=text(context,24,ink,true);title.setSingleLine(true);addView(title,new LayoutParams(-1,-2));
        subtitle=text(context,16,muted,false);subtitle.setSingleLine(true);
        LayoutParams sub=new LayoutParams(-1,-2);sub.topMargin=6;addView(subtitle,sub);
        image=new ImageView(context);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setAdjustViewBounds(true);
        image.setContentDescription("음성 답변 그림");
        // The picture is a copy of the stock answer block, drawn for the stock dark card (white figures and labels).

        // in every theme, as wide as the card.
        pictureTile=new android.widget.FrameLayout(context);
        android.graphics.drawable.GradientDrawable tile=new android.graphics.drawable.GradientDrawable();
        tile.setColor(0xff1d2731);tile.setCornerRadius(14);pictureTile.setBackground(tile);pictureTile.setPadding(14,10,14,10);
        pictureTile.addView(image,new android.widget.FrameLayout.LayoutParams(-1,-1));
        LayoutParams pic=new LayoutParams(-1,0,1);pic.topMargin=14;addView(pictureTile,pic);
        body=text(context,19,ink,false);body.setLineSpacing(4,1);
        LayoutParams words=new LayoutParams(-1,0,1);words.topMargin=14;addView(body,words);
        footer=text(context,13,muted,false);footer.setSingleLine(true);
        LayoutParams foot=new LayoutParams(-1,-2);foot.topMargin=8;addView(footer,foot);
        render(null);
    }
    private static TextView text(Context c,int sp,int color,boolean bold){
        TextView t=new TextView(c);t.setTypeface(kr.blackr.split.core.Fonts.regular(null));t.setTextSize(TypedValue.COMPLEX_UNIT_SP,sp);t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setEllipsize(TextUtils.TruncateAt.END);if(bold)t.setTypeface(kr.blackr.split.core.Fonts.semibold(android.graphics.Typeface.DEFAULT_BOLD));t.setGravity(Gravity.START);
        return t;
    }
    /** Bundle from the provider's "voice_answer_latest": title, subtitle, body, footer, image (PNG). */
    public void render(Bundle a){
        String t=a==null?"":a.getString("title",""),s=a==null?"":a.getString("subtitle",""),b=a==null?"":a.getString("body",""),f=a==null?"":a.getString("footer","");
        title.setText(t.isEmpty()?"음성 답변":t);
        subtitle.setText(s);subtitle.setVisibility(s.isEmpty()?GONE:VISIBLE);
        // Answers whose point is one figure (stock price and change, time): that line is the large one.
        String category=a==null?"":a.getString("category","");
        boolean figure="stock".equals(category)||"time".equals(category)||"market".equals(category);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP,figure?34:16);subtitle.setTextColor(figure?ink:muted);
        subtitle.setSingleLine(!figure);subtitle.setMaxLines(figure?2:1);
        // "price   change": the price large, the change on its own line under it (it was cut off on one line,

        int cut=figure?s.indexOf("   "):-1;
        if(cut>0){
            String price=s.substring(0,cut).trim(),change=s.substring(cut).trim();
            android.text.SpannableString line=new android.text.SpannableString(price+"\n"+change);
            int from=price.length()+1,to=line.length();
            line.setSpan(new android.text.style.RelativeSizeSpan(.62f),from,to,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            int tone=change.indexOf('\u25bc')>=0||change.indexOf('-')>=0?0xff3d8bea:change.indexOf('\u25b2')>=0||change.indexOf('+')>=0?0xffe5484d:muted;
            line.setSpan(new android.text.style.ForegroundColorSpan(tone),from,to,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            subtitle.setText(line);
        }
        Bitmap picture=null;byte[] png=a==null?null:a.getByteArray("image");
        if(png!=null&&png.length>0){try{picture=BitmapFactory.decodeByteArray(png,0,png.length);}catch(RuntimeException|OutOfMemoryError ignored){picture=null;}}
        image.setImageBitmap(picture);pictureTile.setVisibility(picture==null?GONE:VISIBLE);
        body.setText(b);body.setVisibility(b.isEmpty()?GONE:VISIBLE);
        body.setMaxLines(picture!=null?3:8);
        LayoutParams words=(LayoutParams)body.getLayoutParams();
        // With a picture the words take only what they need.
        words.height=picture!=null?-2:0;words.weight=picture!=null?0:1;body.setLayoutParams(words);
        footer.setText(f);
    }
}
