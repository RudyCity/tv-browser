package io.rudycity.tvbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Compact profile list shared by native TV and Compose phone menus. */
final class BrowserProfileUi {
    interface SwitchHandler { void select(BrowserProfile profile); }
    private final Activity activity;
    private final BrowserProfileManager manager;
    private final SwitchHandler handler;
    private AlertDialog dialog;

    BrowserProfileUi(Activity activity, BrowserProfileManager manager, SwitchHandler handler) {
        this.activity = activity;
        this.manager = manager;
        this.handler = handler;
    }

    void show() {
        if (dialog != null) dialog.dismiss();
        ScrollView scroll = new ScrollView(activity);
        LinearLayout content = column();
        int padding = dp(16);
        content.setPadding(padding, dp(4), padding, padding);
        scroll.addView(content);
        TextView intro = text(activity.getString(R.string.profile_explanation), 14, RudyDialogUi.MUTED);
        content.addView(intro);
        boolean supported = WebProfileApi.supported();
        if (!supported || !manager.healthy()) {
            TextView notice = text(activity.getString(!manager.healthy() ?
                    R.string.profile_registry_unavailable : R.string.profile_unavailable), 14, RudyDialogUi.DANGER);
            notice.setPadding(0, dp(8), 0, dp(8));
            content.addView(notice);
        }
        for (BrowserProfile profile : manager.list()) {
            boolean active = profile.id.equals(manager.active().id);
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(8), dp(8), dp(8));
            row.setBackground(RudyDialogUi.cardDrawable(activity, active, false));
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
            rowParams.topMargin = dp(8);
            content.addView(row, rowParams);
            TextView avatar = text(profile.initials(), 18, RudyDialogUi.ON_ACCENT);
            avatar.setGravity(Gravity.CENTER);
            avatar.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(BrowserProfile.COLORS[profile.colorIndex]);
            avatar.setBackground(circle);
            row.addView(avatar, new LinearLayout.LayoutParams(dp(44), dp(44)));
            LinearLayout detail = column();
            detail.setPadding(dp(12), 0, 0, 0);
            row.addView(detail, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView title = text(profile.name, 16, RudyDialogUi.TEXT);
            title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            detail.addView(title);
            String kind = activity.getString(profile.isDefault() ? R.string.profile_original : R.string.profile_isolated);
            detail.addView(text(active ? activity.getString(R.string.profile_active, kind) : kind,
                    12, RudyDialogUi.MUTED));
            Button open = button(R.string.profile_open);
            open.setEnabled(!active && manager.healthy() && (profile.isDefault() || supported));
            open.setContentDescription(activity.getString(R.string.profile_open_named, profile.name));
            open.setOnClickListener(v -> {
                RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                        .setTitle(activity.getString(R.string.profile_open_named, profile.name))
                        .setMessage(R.string.profile_switch_detail)
                        .setNegativeButton(R.string.gesture_cancel, null)
                        .setPositiveButton(R.string.profile_open, (d, index) -> {
                            dialog.dismiss();
                            handler.select(profile);
                        }).create());
            });
            row.addView(open, new LinearLayout.LayoutParams(-2, dp(48)));
            LinearLayout actions = new LinearLayout(activity);
            Button edit = button(R.string.profile_edit);
            edit.setEnabled(manager.healthy());
            edit.setContentDescription(activity.getString(R.string.profile_edit_named, profile.name));
            edit.setOnClickListener(v -> edit(profile));
            actions.addView(edit, new LinearLayout.LayoutParams(0, dp(48), 1f));
            if (!profile.isDefault()) {
                Button delete = button(R.string.profile_delete);
                delete.setTextColor(RudyDialogUi.DANGER);
                delete.setEnabled(!active && supported && manager.healthy());
                delete.setContentDescription(activity.getString(R.string.profile_delete_named, profile.name));
                delete.setOnClickListener(v -> confirmDelete(profile));
                actions.addView(delete, new LinearLayout.LayoutParams(0, dp(48), 1f));
            }
            content.addView(actions);
        }
        Button add = button(R.string.profile_add);
        add.setEnabled(supported && manager.healthy() && manager.list().size() < BrowserProfile.MAX_PROFILES);
        add.setOnClickListener(v -> edit(null));
        content.addView(add, new LinearLayout.LayoutParams(-1, dp(48)));
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                .setTitle(R.string.profile_title).setView(scroll)
                .setNegativeButton(R.string.chrome_close, null).create());
    }

    private void edit(BrowserProfile profile) {
        LinearLayout form = column();
        form.setPadding(dp(20), dp(8), dp(20), dp(8));
        EditText name = new EditText(activity);
        name.setSingleLine(true);
        name.setHint(R.string.profile_name);
        name.setText(profile == null ? "" : profile.name);
        name.setTextColor(RudyDialogUi.TEXT);
        name.setHintTextColor(RudyDialogUi.MUTED);
        name.setMinHeight(dp(48));
        form.addView(name);
        form.addView(text(activity.getString(R.string.profile_avatar_color), 14, RudyDialogUi.MUTED));
        RadioGroup shades = new RadioGroup(activity);
        int[] labels = {R.string.profile_blue, R.string.profile_green, R.string.profile_gold, R.string.profile_coral};
        int[] ids = new int[labels.length];
        for (int i = 0; i < labels.length; i++) {
            RadioButton radio = new RadioButton(activity);
            ids[i] = View.generateViewId();
            radio.setId(ids[i]);
            radio.setTag(i);
            radio.setText(labels[i]);
            radio.setTextColor(BrowserProfile.COLORS[i]);
            radio.setMinHeight(dp(48));
            shades.addView(radio);
        }
        shades.check(ids[profile == null ? manager.list().size() % labels.length : profile.colorIndex]);
        form.addView(shades);
        AlertDialog editor = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                .setTitle(profile == null ? R.string.profile_add : R.string.profile_edit)
                .setView(form).setNegativeButton(R.string.gesture_cancel, null)
                .setPositiveButton(R.string.profile_save, null).create());
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                String validated = BrowserProfile.cleanName(name.getText().toString());
                View selected = shades.findViewById(shades.getCheckedRadioButtonId());
                if (selected == null || !(selected.getTag() instanceof Integer))
                    throw new IllegalStateException("Select a profile color");
                int color = (Integer) selected.getTag();
                if (profile == null) manager.create(validated, color);
                else manager.edit(profile.id, validated, color);
                editor.dismiss();
                show();
            } catch (IllegalArgumentException invalid) {
                name.setError(activity.getString(R.string.profile_name_invalid));
            } catch (IllegalStateException problem) {
                toast(R.string.profile_save_failed);
            }
        });
    }

    private void confirmDelete(BrowserProfile profile) {
        RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                .setTitle(activity.getString(R.string.profile_delete_named, profile.name))
                .setMessage(R.string.profile_delete_detail)
                .setNegativeButton(R.string.gesture_cancel, null)
                .setPositiveButton(R.string.profile_delete, (d, index) -> {
                    try {
                        if (!manager.delete(profile.id)) {
                            toast(R.string.profile_delete_retry);
                            return;
                        }
                        show();
                    } catch (IllegalStateException problem) {
                        toast(R.string.profile_save_failed);
                    }
                }).create());
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }
    private Button button(int label) {
        Button view = new Button(activity);
        view.setAllCaps(false);
        view.setText(label);
        view.setMinHeight(dp(48));
        view.setTextColor(RudyDialogUi.ACCENT);
        view.setFocusable(true);
        return view;
    }
    private int dp(int value) { return RudyDialogUi.dp(activity, value); }
    private void toast(int message) { Toast.makeText(activity, message, Toast.LENGTH_LONG).show(); }
}