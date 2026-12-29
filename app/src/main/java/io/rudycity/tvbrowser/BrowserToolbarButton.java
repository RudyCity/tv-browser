package io.rudycity.tvbrowser;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.Button;

/** Compact, consistently aligned line controls for touch and 10-foot TV chrome. */
final class BrowserToolbarButton extends Button {
    private final BrowserLayoutPolicy.Control control;
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path iconPath = new Path();
    private final boolean tv;
    private boolean saved;

    BrowserToolbarButton(Context context, BrowserLayoutPolicy.Control control, boolean tv) {
        super(context);
        this.control = control;
        this.tv = tv;
        setAllCaps(false);
        setGravity(Gravity.CENTER);
        setPadding(0, 0, 0, 0);
        setMinimumWidth(0);
        setMinimumHeight(0);
        setFocusable(true);
        setTextColor(new ColorStateList(new int[][] {
                {-android.R.attr.state_enabled},
                {android.R.attr.state_focused},
                {}
        }, new int[] {RudyDialogUi.MUTED, RudyDialogUi.ON_ACCENT, RudyDialogUi.TEXT}));
        setTextSize(tv ? 17 : 14);
        setBackground(controlBackground(context, tv));
        setOnFocusChangeListener((view, focused) -> {
            float scale = focused && tv ? 1.06f : 1f;
            view.animate().scaleX(scale).scaleY(scale).setDuration(180).start();
        });
    }

    void showSaved(boolean saved) {
        this.saved = saved;
        setSelected(saved);
        invalidate();
    }

    private static StateListDrawable controlBackground(Context context, boolean tv) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},
                surface(context, RudyDialogUi.TOOLBAR, RudyDialogUi.BORDER_SUBTLE, 1));
        states.addState(new int[]{android.R.attr.state_focused, android.R.attr.state_pressed},
                surface(context, RudyDialogUi.ACCENT, RudyDialogUi.ON_ACCENT, 3));
        states.addState(new int[]{android.R.attr.state_focused},
                surface(context, RudyDialogUi.ACCENT, RudyDialogUi.ON_ACCENT, 2));
        states.addState(new int[]{android.R.attr.state_pressed},
                surface(context, RudyDialogUi.OMNIBOX_FOCUSED, RudyDialogUi.BORDER, 1));
        states.addState(new int[]{android.R.attr.state_selected},
                surface(context, RudyDialogUi.OMNIBOX_FOCUSED, RudyDialogUi.ACCENT, 1));
        states.addState(new int[]{}, surface(context,
                tv ? RudyDialogUi.OMNIBOX : RudyDialogUi.TOOLBAR,
                RudyDialogUi.BORDER_SUBTLE, 1));
        return states;
    }

    private static GradientDrawable surface(Context context, int fill, int outline, int strokeDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setCornerRadius(RudyDialogUi.dp(context, 10));
        drawable.setColor(fill);
        drawable.setStroke(RudyDialogUi.dp(context, strokeDp), outline);
        return drawable;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Go and the live tab counter use legible text, not a platform-dependent glyph.
        if (control == BrowserLayoutPolicy.Control.GO || control == BrowserLayoutPolicy.Control.TABS) return;
        float size = RudyDialogUi.dp(getContext(), tv ? 28 : 22);
        int checkpoint = canvas.save();
        canvas.translate((getWidth() - size) / 2f, (getHeight() - size) / 2f);
        canvas.scale(size / 24f, size / 24f);
        iconPaint.setColor(getCurrentTextColor());
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(1.9f);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);
        iconPath.reset();
        switch (control) {
            case BACK:
                line(canvas, 19, 12, 5, 12); path(11, 6, 5, 12, 11, 18); break;
            case FORWARD:
                line(canvas, 5, 12, 19, 12); path(13, 6, 19, 12, 13, 18); break;
            case HOME:
                path(3, 11, 12, 4, 21, 11);
                line(canvas, 6, 9, 6, 20); line(canvas, 18, 9, 18, 20);
                line(canvas, 6, 20, 10, 20); line(canvas, 14, 20, 18, 20);
                line(canvas, 10, 20, 10, 14); line(canvas, 10, 14, 14, 14);
                line(canvas, 14, 14, 14, 20); break;
            case RELOAD:
                canvas.drawArc(4, 4, 20, 20, 30, 300, false, iconPaint);
                path(20, 4, 20, 9, 15, 9); break;
            case BOOKMARK:
                path(6, 4, 18, 4, 18, 20, 12, 16, 6, 20, 6, 4);
                iconPath.close();
                if (saved) iconPaint.setStyle(Paint.Style.FILL_AND_STROKE);
                break;
            case EXTENSIONS:
                path(4, 5, 10, 5, 10, 8, 14, 8, 14, 5, 20, 5, 20, 11,
                        17, 11, 17, 15, 20, 15, 20, 20, 4, 20, 4, 5);
                break;
            case POINTER:
                path(5, 3, 5, 18, 10, 14, 14, 21, 17, 19, 13, 12, 19, 12, 5, 3);
                break;
            case MENU:
                iconPaint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(5, 12, 1.7f, iconPaint);
                canvas.drawCircle(12, 12, 1.7f, iconPaint);
                canvas.drawCircle(19, 12, 1.7f, iconPaint);
                break;
            default:
                break;
        }
        if (!iconPath.isEmpty()) canvas.drawPath(iconPath, iconPaint);
        canvas.restoreToCount(checkpoint);
    }

    private void line(Canvas canvas, float x1, float y1, float x2, float y2) {
        canvas.drawLine(x1, y1, x2, y2, iconPaint);
    }

    private void path(float... coordinates) {
        iconPath.moveTo(coordinates[0], coordinates[1]);
        for (int i = 2; i < coordinates.length; i += 2) {
            iconPath.lineTo(coordinates[i], coordinates[i + 1]);
        }
    }
}
