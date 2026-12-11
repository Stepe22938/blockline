package io.github.juanluci.starling;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The phone's local-profile launcher. The game and its setup remain Starling's native build. */
final class LauncherHome {
    private static final int BACKGROUND = 0xFF121212;
    private static final int SURFACE = 0xFF242424;
    private static final int MUTED = 0xFFB7B7B7;
    private static final int GREEN = 0xFF458A27;
    private static final int PICK_JAR = 6201;
    private static final int PICK_HMOD = 6202;
    private static final int PICK_PACK = 6203;
    private static final int PICK_SHADER = 6204;
    private final Activity activity;
    private final Runnable onPlay;
    private TextView profile;
    private Button play;
    private LinearLayout mainContent;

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
        page.addView(header(), new LinearLayout.LayoutParams(-1, dp(56)));
        LinearLayout body = new LinearLayout(activity);
        body.addView(sidebar(), new LinearLayout.LayoutParams(dp(154), -1));
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        mainContent = new LinearLayout(activity);
        mainContent.setOrientation(LinearLayout.VERTICAL);
        mainContent.setPadding(dp(14), dp(10), dp(14), dp(14));
        scroll.addView(mainContent);
        body.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1));
        page.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        activity.setContentView(page);
        sectionHome();
        refresh();
    }

    private View header() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(5), dp(12), dp(5));
        row.setBackgroundColor(0xFF242424);
        profile = text("", 12, Color.WHITE, true);
        profile.setPadding(dp(9), dp(9), dp(9), dp(9));
        profile.setBackground(shape(0xFF303030, 2, 0xFF505050));
        profile.setOnClickListener(v -> chooseProfile());
        row.addView(profile, new LinearLayout.LayoutParams(dp(145), -2));
        TextView title = text(activity.getString(R.string.launcher_title), 15, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        play = button(R.string.launcher_play, this::startGame);
        row.addView(play, new LinearLayout.LayoutParams(dp(126), dp(40)));
        return row;
    }

    private View sidebar() {
        LinearLayout side = new LinearLayout(activity);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(dp(7), dp(9), dp(7), dp(8));
        side.setBackgroundColor(0xFF222222);
        nav(side, R.string.launcher_home, this::sectionHome);
        nav(side, R.string.launcher_edition, this::sectionVersions);
        nav(side, R.string.launcher_mods, this::sectionMods);
        nav(side, R.string.launcher_resourcepacks, () -> sectionImport(PICK_PACK));
        nav(side, R.string.launcher_shaders, () -> sectionImport(PICK_SHADER));
        nav(side, R.string.launcher_installed, this::sectionInstalled);
        nav(side, R.string.launcher_settings, this::sectionSettings);
        nav(side, R.string.launcher_skins, this::sectionSkins);
        TextView source = text(activity.getString(R.string.launcher_source), 11, MUTED, false);
        source.setPadding(dp(9), dp(14), 0, dp(8));
        source.setOnClickListener(v -> activity.startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://github.com/Stepe22938/blockline"))));
        side.addView(source);
        return side;
    }

    private void nav(LinearLayout side, int label, Runnable action) {
        TextView item = text(activity.getString(label), 11, Color.WHITE, true);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(10), 0, dp(3), 0);
        item.setBackground(shape(0xFF303030, 0, 0xFF454545));
        item.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(37));
        lp.bottomMargin = dp(2);
        side.addView(item, lp);
    }

    private void sectionHome() {
        mainContent.removeAllViews();
        FrameLayout banner = new FrameLayout(activity);
        ImageView art = new ImageView(activity);
        art.setImageResource(R.drawable.launcher_banner);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        banner.addView(art, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout overlay = new LinearLayout(activity);
        overlay.setOrientation(LinearLayout.VERTICAL);
        overlay.setPadding(dp(14), dp(10), dp(14), dp(10));
        overlay.setBackgroundColor(0xED171717);
        TextView heading = text(activity.getString(R.string.launcher_hero), 22, Color.WHITE, true);
        overlay.addView(heading);
        TextView subtitle = text(activity.getString(R.string.launcher_subtitle), 12, MUTED, false);
        subtitle.setPadding(0, dp(5), 0, dp(9));
        overlay.addView(subtitle);
        overlay.addView(button(R.string.launcher_versions_action, this::sectionVersions),
                new LinearLayout.LayoutParams(dp(150), dp(35)));
        FrameLayout.LayoutParams overlayLp = new FrameLayout.LayoutParams(dp(280), -2, Gravity.BOTTOM | Gravity.LEFT);
        overlayLp.leftMargin = dp(12);
        overlayLp.bottomMargin = dp(12);
        banner.addView(overlay, overlayLp);
        mainContent.addView(banner, new LinearLayout.LayoutParams(-1, dp(225)));
        TextView search = text(activity.getString(R.string.launcher_quick_actions), 12, MUTED, true);
        search.setPadding(0, dp(12), 0, dp(7));
        mainContent.addView(search);
        LinearLayout cards = new LinearLayout(activity);
        cards.addView(card(R.string.launcher_version_card, R.string.launcher_version_description,
                R.string.launcher_install, this::startGame), new LinearLayout.LayoutParams(0, dp(112), 1));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(dp(10), 1);
        cards.addView(new View(activity), gap);
        cards.addView(card(R.string.launcher_mod_card, R.string.launcher_mod_description,
                R.string.launcher_convert, this::pickJar), new LinearLayout.LayoutParams(0, dp(112), 1));
        mainContent.addView(cards);
    }

    private View card(int heading, int detail, int action, Runnable onClick) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(11), dp(9), dp(11), dp(8));
        card.setBackground(shape(SURFACE, 2, 0xFF595959));
        card.addView(text(activity.getString(heading), 15, Color.WHITE, true));
        TextView body = text(activity.getString(detail), 10, MUTED, false);
        body.setPadding(0, dp(4), 0, dp(5));
        card.addView(body);
        card.addView(button(action, onClick), new LinearLayout.LayoutParams(dp(120), dp(31)));
        return card;
    }

    private Button button(int label, Runnable onClick) {
        Button result = new Button(activity);
        result.setAllCaps(false);
        result.setText(label);
        result.setTextColor(Color.WHITE);
        result.setTextSize(12);
        result.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        result.setBackground(shape(GREEN, 2, 0xFF32621B));
        result.setOnClickListener(v -> onClick.run());
        return result;
    }

    private void section(int heading, int description) {
        mainContent.removeAllViews();
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(16), dp(20), dp(18));
        panel.setBackground(shape(0xFF1F1F1F, 8, 0xFF4A4A4A));
        TextView title = text(activity.getString(heading), 24, Color.WHITE, true);
        panel.addView(title);
        TextView subtitle = text(activity.getString(description), 13, MUTED, false);
        subtitle.setPadding(0, dp(8), 0, dp(15));
        panel.addView(subtitle);
        mainContent.addView(panel, new LinearLayout.LayoutParams(-1, -2));
    }

    private void action(int label, Runnable onClick) {
        Button control = button(label, onClick);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(220), dp(42));
        lp.topMargin = dp(10);
        mainContent.addView(control, lp);
    }

    private void sectionVersions() {
        section(R.string.launcher_versions_title, R.string.launcher_versions_description);
        action(R.string.launcher_install, this::startGame);
    }

    private void sectionMods() {
        section(R.string.launcher_mods, R.string.launcher_mods_description);
        action(R.string.launcher_convert, this::pickJar);
        action(R.string.launcher_import_hmod, () -> pick(PICK_HMOD));
    }

    private void sectionImport(int kind) {
        section(kind == PICK_PACK ? R.string.launcher_resourcepacks : R.string.launcher_shaders,
                kind == PICK_PACK ? R.string.launcher_packs_description : R.string.launcher_shaders_description);
        action(R.string.launcher_choose_file, () -> pick(kind));
    }

    private void sectionInstalled() {
        section(R.string.launcher_installed, R.string.launcher_installed_description);
        action(R.string.launcher_mods, this::sectionMods);
    }

    private void sectionSettings() {
        section(R.string.launcher_settings, R.string.launcher_settings_description);
        action(R.string.launcher_profiles, this::chooseProfile);
    }

    private void sectionSkins() {
        section(R.string.launcher_skins, R.string.launcher_skins_description);
        action(R.string.launcher_play, this::startGame);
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
            play.setText(selected ? R.string.launcher_play : R.string.launcher_choose_profile);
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

    private static native String convertJar(String source, String work) throws IOException;

    private void pickJar() {
        pick(PICK_JAR);
    }

    private void pick(int request) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        activity.startActivityForResult(intent, request);
    }

    void onActivityResult(int request, int result, Intent data) {
        if (result != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        String name = displayName(uri);
        String extension = request == PICK_JAR ? ".jar" : request == PICK_HMOD ? ".hmod" : ".zip";
        if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(extension)) {
            message(activity.getString(R.string.launcher_wrong_file, extension));
            return;
        }
        if (request == PICK_JAR) portJar(uri);
        else if (request == PICK_HMOD || request == PICK_PACK || request == PICK_SHADER)
            importFile(uri, name);
    }

    private String displayName(Uri uri) {
        try (Cursor cursor = activity.getContentResolver().query(
                uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String value = cursor.getString(0);
                if (value != null) return value;
            }
        } catch (Exception ignored) { }
        String last = uri.getLastPathSegment();
        return last == null ? "" : last;
    }

    private File newWork() throws IOException {
        File work = new File(activity.getCacheDir(), "blockline-" + System.nanoTime());
        if (!work.mkdir()) throw new IOException("Could not create temporary folder");
        return work;
    }

    private void copyUri(Uri uri, File target) throws IOException {
        try (InputStream input = activity.getContentResolver().openInputStream(uri);
                OutputStream output = new FileOutputStream(target)) {
            if (input == null) throw new IOException("Could not open file");
            byte[] buffer = new byte[65536];
            long total = 0;
            for (int n; (n = input.read(buffer)) != -1; ) {
                total += n;
                if (total > 512L * 1024 * 1024) throw new IOException("File is over 512 MiB");
                output.write(buffer, 0, n);
            }
        }
    }

    private void portJar(Uri uri) {
        android.widget.Toast.makeText(activity, R.string.launcher_converting,
                android.widget.Toast.LENGTH_LONG).show();
        new Thread(() -> {
            File work = null;
            try {
                work = newWork();
                File jar = new File(work, "input.jar");
                copyUri(uri, jar);
                System.loadLibrary("horizon_android");
                JSONObject result = new JSONObject(convertJar(jar.getAbsolutePath(), work.getAbsolutePath()));
                File finalWork = work;
                activity.runOnUiThread(() -> showPortResult(result, finalWork));
            } catch (Exception | LinkageError error) {
                remove(work);
                activity.runOnUiThread(() -> message(activity.getString(
                        R.string.launcher_convert_error, error.getMessage())));
            }
        }, "blockline-port").start();
    }

    private void showPortResult(JSONObject result, File work) {
        StringBuilder details = new StringBuilder(result.optString("summary"));
        JSONArray skipped = result.optJSONArray("skipped");
        if (skipped != null && skipped.length() > 0) {
            details.append("\n\n").append(activity.getString(R.string.launcher_not_ported));
            for (int i = 0; i < Math.min(skipped.length(), 5); i++)
                details.append("\n• ").append(skipped.optString(i));
        }
        new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.launcher_port_result,
                        result.optString("name"), result.optString("verdict")))
                .setMessage(details.toString())
                .setPositiveButton(R.string.launcher_install_port, (dialog, which) -> {
                    File file = new File(result.optString("file"));
                    String id = result.optString("id", "mod");
                    installFile(file, id + ".hmod", work);
                })
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> remove(work))
                .show();
    }

    private void importFile(Uri uri, String name) {
        new Thread(() -> {
            File work = null;
            try {
                work = newWork();
                String safe = name.replaceAll("[^A-Za-z0-9_.-]", "_");
                File file = new File(work, safe);
                copyUri(uri, file);
                installFileOnWorker(file, safe);
                remove(work);
                activity.runOnUiThread(this::startGame);
            } catch (Exception error) {
                remove(work);
                activity.runOnUiThread(() -> message(activity.getString(
                        R.string.launcher_import_error, error.getMessage())));
            }
        }, "blockline-import").start();
    }

    private void installFile(File file, String name, File work) {
        new Thread(() -> {
            try {
                installFileOnWorker(file, name);
                remove(work);
                activity.runOnUiThread(this::startGame);
            } catch (Exception error) {
                remove(work);
                activity.runOnUiThread(() -> message(activity.getString(
                        R.string.launcher_import_error, error.getMessage())));
            }
        }, "blockline-install").start();
    }

    private void installFileOnWorker(File file, String name) throws IOException {
        File inbox = new File(activity.getFilesDir(), "import-inbox");
        if (!inbox.isDirectory() && !inbox.mkdirs()) throw new IOException("Could not create inbox");
        String safe = name.replaceAll("[^A-Za-z0-9_.-]", "_");
        File target = new File(inbox, safe);
        File part = new File(inbox, safe + ".part");
        try (InputStream input = new FileInputStream(file);
                OutputStream output = new FileOutputStream(part)) {
            byte[] buffer = new byte[65536];
            for (int n; (n = input.read(buffer)) != -1; ) output.write(buffer, 0, n);
        } catch (IOException error) {
            part.delete();
            throw error;
        }
        if (!part.renameTo(target)) {
            part.delete();
            throw new IOException("Could not finish import");
        }
    }

    private void remove(File path) {
        if (path == null || !path.exists()) return;
        if (java.nio.file.Files.isSymbolicLink(path.toPath())) {
            path.delete();
            return;
        }
        File[] children = path.listFiles();
        if (children != null) for (File child : children) remove(child);
        path.delete();
    }

    private void message(String text) {
        new AlertDialog.Builder(activity).setMessage(text)
                .setPositiveButton(android.R.string.ok, null).show();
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
