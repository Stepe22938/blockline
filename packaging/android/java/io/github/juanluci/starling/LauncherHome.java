package io.github.juanluci.starling;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The phone's local-profile launcher. The game and its setup remain Starling's native build. */
final class LauncherHome {
    private static final int BACKGROUND = 0xFF181A1D;
    private static final int SURFACE = 0xFF262A2E;
    private static final int MUTED = 0xFFADBAAC;
    private static final int GREEN = 0xFF3C8527;
    private final Activity activity;
    private final Runnable onPlay;
    private TextView profile;
    private TextView status;
    private Button play;

    LauncherHome(Activity activity, Runnable onPlay) {
        this.activity = activity;
        this.onPlay = onPlay;
    }

    void show() {
        // Android 8 refuses orientation changes from this translucent routing activity.
        try {
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        } catch (IllegalStateException ignored) {
            // The layout remains usable in the current orientation.
        }
        View decor = activity.getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= 30) {
            activity.getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController bars = decor.getWindowInsetsController();
            if (bars != null) {
                bars.hide(WindowInsets.Type.systemBars());
                bars.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
        }

        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(BACKGROUND);
        page.addView(header());
        page.addView(hero(), new LinearLayout.LayoutParams(-1, 0, 1));
        page.addView(footer());
        activity.setContentView(page);
        refresh();
    }

    private View header() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(24), dp(8), dp(24), dp(8));
        row.setBackgroundColor(0xFF202428);
        TextView title = text(activity.getString(R.string.launcher_title), 21, Color.WHITE, true);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        profile = text("", 14, Color.WHITE, true);
        profile.setPadding(dp(15), dp(9), dp(15), dp(9));
        profile.setBackground(shape(SURFACE, 5, 0xFF50575A));
        profile.setOnClickListener(v -> chooseProfile());
        row.addView(profile);
        return row;
    }

    private View hero() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        column.setPadding(dp(24), dp(22), dp(24), dp(22));
        column.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF1B2B27, 0xFF23382C, 0xFF10191D}));

        TextView edition = text(activity.getString(R.string.launcher_edition), 12, 0xFFD2E4C9, true);
        edition.setLetterSpacing(0.17f);
        column.addView(edition);
        TextView heading = text(activity.getString(R.string.launcher_hero), 38, Color.WHITE, true);
        heading.setGravity(Gravity.CENTER);
        column.addView(heading);
        TextView subtitle = text(activity.getString(R.string.launcher_subtitle), 14, 0xFFD1DDD0, false);
        subtitle.setGravity(Gravity.CENTER);
        column.addView(subtitle);
        TextView version = text(activity.getString(R.string.launcher_version), 13, MUTED, false);
        version.setPadding(0, dp(18), 0, 0);
        column.addView(version);
        TextView source = text(activity.getString(R.string.launcher_source), 12, 0xFFBCE9B0, false);
        source.setPadding(dp(8), dp(7), dp(8), dp(7));
        source.setOnClickListener(v -> activity.startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://github.com/starling-client/starling"))));
        column.addView(source);
        scroll.addView(column);
        return scroll;
    }

    private View footer() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(24), dp(10), dp(24), dp(10));
        row.setBackgroundColor(0xFF202428);
        LinearLayout info = new LinearLayout(activity);
        info.setOrientation(LinearLayout.VERTICAL);
        TextView label = text(activity.getString(R.string.launcher_profile_label), 12, MUTED, false);
        info.addView(label);
        status = text("", 14, Color.WHITE, true);
        info.addView(status);
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        play = new Button(activity);
        play.setAllCaps(false);
        play.setText(R.string.launcher_play);
        play.setTextColor(Color.WHITE);
        play.setTextSize(19);
        play.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        play.setBackground(shape(GREEN, 4, 0xFF72B64A));
        play.setOnClickListener(v -> startGame());
        row.addView(play, new LinearLayout.LayoutParams(dp(190), dp(54)));
        return row;
    }

    private TextView text(String content, int size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(content);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return view;
    }

    private GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(fill);
        result.setCornerRadius(dp(radius));
        result.setStroke(dp(1), stroke);
        return result;
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private File accountFile() {
        return new File(new File(activity.getFilesDir(), "accounts"), "accounts.json");
    }

    private JSONObject readAccounts() throws IOException, JSONException {
        File path = accountFile();
        if (!path.exists()) {
            JSONObject empty = new JSONObject();
            empty.put("accounts", new JSONArray());
            empty.put("selected", JSONObject.NULL);
            empty.put("offline", new JSONArray());
            empty.put("offline_selected", JSONObject.NULL);
            return empty;
        }
        try (FileInputStream input = new FileInputStream(path)) {
            byte[] data = new byte[(int) path.length()];
            int read = 0;
            while (read < data.length) {
                int count = input.read(data, read, data.length - read);
                if (count < 0) break;
                read += count;
            }
            return new JSONObject(new String(data, 0, read, StandardCharsets.UTF_8));
        }
    }

    private void saveAccounts(JSONObject accounts) throws IOException {
        File path = accountFile();
        if (!path.getParentFile().isDirectory() && !path.getParentFile().mkdirs()) {
            throw new IOException("account folder");
        }
        File part = new File(path.getParentFile(), "accounts.json.part");
        try (FileOutputStream output = new FileOutputStream(part)) {
            output.write((accounts.toString(2) + "\n").getBytes(StandardCharsets.UTF_8));
            output.getFD().sync();
        } catch (JSONException error) {
            throw new IOException(error);
        }
        if (!part.renameTo(path)) {
            throw new IOException("could not save account");
        }
    }

    private void refresh() {
        try {
            JSONObject accounts = readAccounts();
            String name = accounts.optString("offline_selected", "");
            boolean selected = !name.isEmpty() && !"null".equals(name);
            profile.setText(selected ? name + "  ▾" : activity.getString(R.string.launcher_choose_profile));
            status.setText(selected ? activity.getString(R.string.launcher_local_name, name)
                    : activity.getString(R.string.launcher_no_profile));
            play.setEnabled(selected);
            play.setAlpha(selected ? 1f : 0.5f);
        } catch (Exception error) {
            failure();
        }
    }

    private void chooseProfile() {
        try {
            JSONArray saved = readAccounts().optJSONArray("offline");
            int count = saved == null ? 0 : saved.length();
            String[] choices = new String[count + 1];
            for (int i = 0; i < count; i++) choices[i] = saved.optString(i);
            choices[count] = activity.getString(R.string.launcher_add_profile);
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.launcher_profiles)
                    .setItems(choices, (dialog, which) -> {
                        if (which == count) addProfile();
                        else selectProfile(choices[which]);
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        } catch (Exception error) {
            failure();
        }
    }

    private void addProfile() {
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(16)});
        input.setHint(R.string.launcher_name_hint);
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setPadding(dp(22), dp(4), dp(22), 0);
        wrap.addView(input, new LinearLayout.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.launcher_add_profile)
                .setMessage(R.string.launcher_local_explainer)
                .setView(wrap)
                .setPositiveButton(R.string.launcher_save, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = input.getText().toString().trim();
                    if (!name.matches("[A-Za-z0-9_]{1,16}")) {
                        input.setError(activity.getString(R.string.launcher_invalid_name));
                        return;
                    }
                    if (selectProfile(name)) dialog.dismiss();
                }));
        dialog.show();
    }

    private boolean selectProfile(String name) {
        try {
            JSONObject accounts = readAccounts();
            JSONArray offline = accounts.optJSONArray("offline");
            if (offline == null) offline = new JSONArray();
            boolean found = false;
            for (int i = 0; i < offline.length(); i++) {
                if (name.equals(offline.optString(i))) found = true;
            }
            if (!found) offline.put(name);
            accounts.put("offline", offline);
            accounts.put("offline_selected", name);
            accounts.put("selected", JSONObject.NULL);
            saveAccounts(accounts);
            refresh();
            return true;
        } catch (Exception error) {
            failure();
            return false;
        }
    }

    private void startGame() {
        try {
            String selected = readAccounts().optString("offline_selected", "");
            if (selected.isEmpty() || "null".equals(selected)) {
                chooseProfile();
                return;
            }
            // Starling's existing start(private, home) reads this request and opens the game.
            try (FileOutputStream marker =
                    new FileOutputStream(new File(activity.getFilesDir(), "launcher-play"))) {
                marker.write(new byte[0]);
            }
            onPlay.run();
        } catch (Exception error) {
            failure();
        }
    }

    private void failure() {
        new AlertDialog.Builder(activity).setMessage(R.string.launcher_save_error)
                .setPositiveButton(android.R.string.ok, null).show();
    }
}
