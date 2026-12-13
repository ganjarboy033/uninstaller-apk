package com.light.uninstaller;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** Lightweight native app manager. Uninstalls always use Android's system confirmation UI. */
public final class MainActivity extends Activity {
    private static final int REQUEST_UNINSTALL = 41;

    private final ArrayList<AppEntry> allApps = new ArrayList<>();
    private final ArrayList<AppEntry> visibleApps = new ArrayList<>();
    private final HashSet<String> selectedPackages = new HashSet<>();

    private EditText searchField;
    private TextView countLabel;
    private Button selectModeButton;
    private Button uninstallSelectedButton;
    private ListView appList;
    private AppAdapter adapter;
    private boolean selectionMode;

    private ArrayList<String> uninstallQueue;
    private int uninstallQueueIndex;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        buildInterface();
        loadUserApps();
    }

    private void buildInterface() {
        int pad = dp(16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, dp(8));
        root.setBackgroundColor(0xFFF7F8FA);

        TextView title = new TextView(this);
        title.setText("App Uninstaller");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(0xFF17212B);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView subtitle = new TextView(this);
        subtitle.setText("Kelola aplikasi pengguna di perangkat ini");
        subtitle.setTextSize(12);
        subtitle.setTextColor(0xFF697586);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
        subParams.bottomMargin = dp(12);
        root.addView(subtitle, subParams);

        searchField = new EditText(this);
        searchField.setSingleLine(true);
        searchField.setTextSize(15);
        searchField.setHint("Cari nama atau paket aplikasi…");
        searchField.setPadding(dp(12), 0, dp(12), 0);
        searchField.setBackgroundColor(0xFFFFFFFF);
        root.addView(searchField, new LinearLayout.LayoutParams(-1, dp(48)));

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(-1, -2);
        actionParams.topMargin = dp(8);
        actionParams.bottomMargin = dp(6);
        root.addView(actionRow, actionParams);

        countLabel = new TextView(this);
        countLabel.setTextSize(12);
        countLabel.setTextColor(0xFF586575);
        actionRow.addView(countLabel, new LinearLayout.LayoutParams(0, -2, 1));

        selectModeButton = new Button(this);
        selectModeButton.setText("Pilih banyak");
        selectModeButton.setAllCaps(false);
        selectModeButton.setTextSize(12);
        actionRow.addView(selectModeButton, new LinearLayout.LayoutParams(-2, dp(42)));
        selectModeButton.setOnClickListener(v -> toggleSelectionMode());

        appList = new ListView(this);
        appList.setDividerHeight(dp(1));
        appList.setBackgroundColor(0xFFFFFFFF);
        adapter = new AppAdapter();
        appList.setAdapter(adapter);
        root.addView(appList, new LinearLayout.LayoutParams(-1, 0, 1));

        uninstallSelectedButton = new Button(this);
        uninstallSelectedButton.setText("Uninstall Terpilih (0)");
        uninstallSelectedButton.setAllCaps(false);
        uninstallSelectedButton.setVisibility(View.GONE);
        LinearLayout.LayoutParams uninstallParams = new LinearLayout.LayoutParams(-1, dp(48));
        uninstallParams.topMargin = dp(8);
        root.addView(uninstallSelectedButton, uninstallParams);
        uninstallSelectedButton.setOnClickListener(v -> beginBatchUninstall());

        setContentView(root);

        searchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterApps(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private void loadUserApps() {
        allApps.clear();
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> installed = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        for (ApplicationInfo info : installed) {
            if ((info.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
            if (getPackageName().equals(info.packageName)) continue;
            CharSequence rawLabel = pm.getApplicationLabel(info);
            String label = rawLabel == null ? info.packageName : rawLabel.toString();
            allApps.add(new AppEntry(label, info.packageName));
        }
        final Collator collator = Collator.getInstance(Locale.getDefault());
        Collections.sort(allApps, new Comparator<AppEntry>() {
            @Override public int compare(AppEntry a, AppEntry b) {
                return collator.compare(a.label, b.label);
            }
        });
        filterApps(searchField == null ? "" : searchField.getText().toString());
    }

    private void filterApps(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        visibleApps.clear();
        for (AppEntry entry : allApps) {
            if (needle.isEmpty()
                    || entry.label.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.packageName.toLowerCase(Locale.ROOT).contains(needle)) {
                visibleApps.add(entry);
            }
        }
        if (adapter != null) adapter.notifyDataSetChanged();
        updateCountLabel();
    }

    private void updateCountLabel() {
        if (countLabel != null) {
            countLabel.setText(visibleApps.size() + " dari " + allApps.size() + " aplikasi"
                    + (selectionMode ? " • " + selectedPackages.size() + " dipilih" : ""));
        }
        if (uninstallSelectedButton != null) {
            uninstallSelectedButton.setText("Uninstall Terpilih (" + selectedPackages.size() + ")");
            uninstallSelectedButton.setEnabled(!selectedPackages.isEmpty());
        }
    }

    private void toggleSelectionMode() {
        selectionMode = !selectionMode;
        if (!selectionMode) selectedPackages.clear();
        selectModeButton.setText(selectionMode ? "Selesai" : "Pilih banyak");
        uninstallSelectedButton.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
        updateCountLabel();
    }

    private void toggleSelected(AppEntry entry) {
        if (selectedPackages.contains(entry.packageName)) {
            selectedPackages.remove(entry.packageName);
        } else {
            selectedPackages.add(entry.packageName);
        }
        adapter.notifyDataSetChanged();
        updateCountLabel();
    }

    private void requestUninstall(String packageName) {
        try {
            Intent intent = new Intent(Intent.ACTION_UNINSTALL_PACKAGE,
                    Uri.parse("package:" + packageName));
            intent.putExtra(Intent.EXTRA_RETURN_RESULT, true);
            startActivityForResult(intent, REQUEST_UNINSTALL);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak dapat membuka dialog uninstall: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void beginBatchUninstall() {
        if (selectedPackages.isEmpty()) {
            Toast.makeText(this, "Pilih minimal satu aplikasi.", Toast.LENGTH_SHORT).show();
            return;
        }
        uninstallQueue = new ArrayList<>();
        // Keep the confirmation sequence in the same alphabetical order as the app list.
        for (AppEntry entry : allApps) {
            if (selectedPackages.contains(entry.packageName)) uninstallQueue.add(entry.packageName);
        }
        uninstallQueueIndex = 0;
        launchNextUninstall();
    }

    private void launchNextUninstall() {
        if (uninstallQueue == null) return;
        if (uninstallQueueIndex >= uninstallQueue.size()) {
            uninstallQueue = null;
            selectedPackages.clear();
            selectionMode = false;
            selectModeButton.setText("Pilih banyak");
            uninstallSelectedButton.setVisibility(View.GONE);
            loadUserApps();
            Toast.makeText(this, "Proses uninstall selesai.", Toast.LENGTH_SHORT).show();
            return;
        }
        String packageName = uninstallQueue.get(uninstallQueueIndex++);
        try {
            getPackageManager().getApplicationInfo(packageName, 0);
            Intent intent = new Intent(Intent.ACTION_UNINSTALL_PACKAGE,
                    Uri.parse("package:" + packageName));
            intent.putExtra(Intent.EXTRA_RETURN_RESULT, true);
            startActivityForResult(intent, REQUEST_UNINSTALL);
        } catch (PackageManager.NameNotFoundException missing) {
            launchNextUninstall();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal membuka uninstall untuk " + packageName,
                    Toast.LENGTH_SHORT).show();
            launchNextUninstall();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_UNINSTALL) return;
        if (uninstallQueue != null) {
            launchNextUninstall();
        } else {
            loadUserApps();
        }
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class AppEntry {
        final String label;
        final String packageName;
        AppEntry(String label, String packageName) {
            this.label = label;
            this.packageName = packageName;
        }
    }

    private final class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return visibleApps.size(); }
        @Override public Object getItem(int position) { return visibleApps.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            final AppEntry entry = visibleApps.get(position);
            RowHolder holder;
            LinearLayout row;
            if (convertView == null) {
                row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(10), dp(7), dp(12), dp(7));

                CheckBox checkBox = new CheckBox(MainActivity.this);
                TextView name = new TextView(MainActivity.this);
                name.setTextSize(14);
                name.setTextColor(0xFF202A35);
                name.setPadding(dp(6), dp(4), dp(4), dp(4));
                row.addView(checkBox, new LinearLayout.LayoutParams(dp(42), dp(48)));
                row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
                holder = new RowHolder(checkBox, name);
                row.setTag(holder);
            } else {
                row = (LinearLayout) convertView;
                holder = (RowHolder) row.getTag();
            }

            holder.name.setText(entry.label + "\n" + entry.packageName);
            holder.checkBox.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
            holder.checkBox.setOnCheckedChangeListener(null);
            holder.checkBox.setChecked(selectedPackages.contains(entry.packageName));
            holder.checkBox.setOnCheckedChangeListener((button, checked) -> {
                if (!selectionMode) return;
                if (checked) selectedPackages.add(entry.packageName);
                else selectedPackages.remove(entry.packageName);
                updateCountLabel();
            });
            row.setOnClickListener(v -> {
                if (selectionMode) toggleSelected(entry);
                else requestUninstall(entry.packageName);
            });
            return row;
        }
    }

    private static final class RowHolder {
        final CheckBox checkBox;
        final TextView name;
        RowHolder(CheckBox checkBox, TextView name) {
            this.checkBox = checkBox;
            this.name = name;
        }
    }
}
