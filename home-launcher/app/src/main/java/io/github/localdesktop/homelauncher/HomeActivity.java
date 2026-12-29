package io.github.localdesktop.homelauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends Activity {
    private static final String DEFAULT_PACKAGE = "io.github.localdesktop";
    private static final String PREFS = "desktop_home";
    private static final String KEY_PACKAGE = "target_package";
    private static final String KEY_LAST_HOME = "last_home_press";
    private String targetPackage;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        handleLaunch(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleLaunch(intent);
    }

    private void handleLaunch(Intent intent) {
        targetPackage = getPreferences(MODE_PRIVATE).getString(KEY_PACKAGE, DEFAULT_PACKAGE);
        if (!isInstalled(targetPackage)) targetPackage = null;
        boolean menuIcon = intent != null && intent.getComponent() != null
            && intent.getComponent().getClassName().equals(getPackageName() + ".LauncherMenu");
        if (menuIcon) { showMenu(); return; }
        SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        long now = android.os.SystemClock.elapsedRealtime();
        long previous = prefs.getLong(KEY_LAST_HOME, -10000);
        prefs.edit().putLong(KEY_LAST_HOME, now).apply();
        if (now - previous <= 3000) { showMenu(); return; }
        if (targetPackage == null) chooseApp(); else openTarget();
    }

    private void showMenu() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(28, 28, 28, 28);
        TextView title = new TextView(this);
        title.setText("Launcher Menu");
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);
        page.addView(title);
        addButton(page, "All apps", this::showApps);
        addButton(page, "Android Settings", () -> startActivity(new Intent(Settings.ACTION_SETTINGS)));
        setContentView(page);
    }

    private void addButton(LinearLayout page, String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 12, 0, 0);
        page.addView(button, params);
        button.setOnClickListener(view -> action.run());
    }

    private boolean isInstalled(String packageName) {
        if (packageName == null) return false;
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        return launch != null;
    }

    private void openTarget() {
        if (!isInstalled(targetPackage)) { chooseApp(); return; }
        Intent launch = getPackageManager().getLaunchIntentForPackage(targetPackage);
        if (launch != null) startActivity(launch);
    }

    private void chooseApp() {
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = getPackageManager().queryIntentActivities(query, 0);
        List<ResolveInfo> apps = new ArrayList<>();
        for (ResolveInfo info : found) {
            if (!getPackageName().equals(info.activityInfo.packageName)) apps.add(info);
        }
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) labels[i] = apps.get(i).loadLabel(getPackageManager()).toString();
        new AlertDialog.Builder(this).setTitle("Choose Local Desktop")
            .setItems(labels, (dialog, which) -> {
                targetPackage = apps.get(which).activityInfo.packageName;
                getPreferences(MODE_PRIVATE).edit().putString(KEY_PACKAGE, targetPackage).apply();
                openTarget();
            }).setCancelable(false).show();
    }

    private void showApps() {
        Intent apps = new Intent(Intent.ACTION_ALL_APPS);
        if (apps.resolveActivity(getPackageManager()) != null) startActivity(apps);
        else startActivity(new Intent(Settings.ACTION_SETTINGS));
    }
}
