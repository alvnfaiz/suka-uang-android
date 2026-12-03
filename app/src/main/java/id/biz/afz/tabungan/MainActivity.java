package id.biz.afz.tabungan;

import android.animation.ValueAnimator;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.content.ClipData;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.DragEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.ArrayList;
import java.util.function.LongConsumer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String API = BuildConfig.API_BASE_URL;
    private static final int[] DENOMINATIONS = {100000, 50000, 20000, 10000, 5000, 2000, 1000, 1001};
    private static final int BACKGROUND = 0xff101919;
    private static final int SPLASH_BACKGROUND = 0xff101919;
    private static final int SURFACE = 0xff192726;
    private static final int INK = 0xffedf8f2;
    private static final int MUTED = 0xffa9c1b8;
    private static final int MINT = 0xff99e5ba;
    private static final int PALE = 0xff25403a;
    private static final int WARNING = 0xffffa6aa;
    private static final int WARNING_SURFACE = 0xff40282d;
    private static final int DIVIDER = 0xff344440;
    private static final int HOME = 0;
    private static final int CELENGAN = 1;
    private static final int HISTORY = 2;
    private static final int TARGET = 3;
    private static final int PROFILE = 4;
    private static final int ADD = 5;
    private static final int[] NAV_DESTINATIONS = {HOME, CELENGAN, ADD, TARGET, PROFILE};
    private static final String[] NAV_LABELS = {"Home", "Celengan", "Tambah", "Target", "Profil"};
    private static final String[] TITLES = {"", "Celengan", "", "Target tabungan", "Profil"};
    private static final int PASSWORD = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
    private static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter HISTORY_DAY = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", ID);
    private static final DateTimeFormatter HISTORY_TIME = DateTimeFormatter.ofPattern("HH:mm:ss", ID);
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private Typeface regularFont;
    private Typeface displayFont;
    private LinearLayout root;
    private LinearLayout body;
    private Dialog activeDialog;
    private String token;
    private int tab;
    private int collectionTab = CELENGAN;
    private long screen;
    private Runnable backAction;
    private long lastHomeBalance = -1;
    private LongConsumer updateHomeBalance;
    private LocalDate lastHistoryDay;
    private boolean savingGoalOrder;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            regularFont = Typeface.createFromAsset(getAssets(), "fonts/BankGothic.ttf");
            displayFont = Typeface.create(regularFont, Typeface.BOLD);
        } catch (RuntimeException unavailable) {
            regularFont = Typeface.create("sans-serif", Typeface.NORMAL);
            displayFont = loadFont("ChakraPetch-Bold.ttf", Typeface.BOLD);
        }
        token = getPreferences(MODE_PRIVATE).getString("session", "");
        if (state != null) {
            lastHomeBalance = state.getLong("last_home_balance", -1);
        }
        if (state == null) splash();
        else openApp();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putLong("last_home_balance", lastHomeBalance);
        super.onSaveInstanceState(state);
    }

    private Typeface loadFont(String filename, int style) {
        try {
            return Typeface.createFromAsset(getAssets(), "fonts/" + filename);
        } catch (RuntimeException unavailable) {
            return Typeface.create("sans-serif", style);
        }
    }

    private void openApp() {
        if (isFinishing() || isDestroyed()) return;
        getWindow().setBackgroundDrawable(new ColorDrawable(BACKGROUND));
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(SURFACE);
        getWindow().getDecorView().setSystemUiVisibility(0);
        if (token.isEmpty()) login(); else loadTab(HOME);
    }

    private void splash() {
        getWindow().setStatusBarColor(SPLASH_BACKGROUND);
        getWindow().setNavigationBarColor(SPLASH_BACKGROUND);
        getWindow().getDecorView().setSystemUiVisibility(0);
        LinearLayout screen = column();
        screen.setBackgroundColor(SPLASH_BACKGROUND);
        SplashArtwork artwork = new SplashArtwork(this);
        screen.addView(artwork, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(screen);
        screen.postDelayed(this::openApp, 950);
    }

    @Override protected void onDestroy() {
        if (activeDialog != null) activeDialog.dismiss();
        network.shutdownNow();
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (backAction != null) backAction.run();
        else super.onBackPressed();
    }

    private int dp(float amount) { return Math.round(amount * getResources().getDisplayMetrics().density); }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private RippleDrawable ripple(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x3099e5ba),
            rounded(color, radius), rounded(Color.WHITE, radius));
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(bold && size >= 20 ? displayFont
            : bold ? Typeface.create("sans-serif-medium", Typeface.NORMAL) : regularFont);
        return view;
    }

    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        parent.addView(child, params);
    }

    private Button button(String text, boolean primary) {
        Button view = new Button(this);
        view.setAllCaps(false);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setText(text);
        view.setTextColor(primary ? BACKGROUND : INK);
        view.setMinHeight(dp(48));
        view.setBackground(ripple(primary ? MINT : PALE, 10));
        view.setStateListAnimator(null);
        return view;
    }

    private EditText input(String hint, int type) {
        EditText view = new EditText(this);
        view.setSingleLine();
        view.setInputType(type);
        view.setTypeface(regularFont);
        view.setHint(hint);
        view.setTextColor(INK);
        view.setHintTextColor(MUTED);
        view.setMinHeight(dp(52));
        view.setPadding(dp(14), dp(8), dp(14), dp(8));
        view.setBackground(rounded(PALE, 12));
        return view;
    }

    private EditText passwordField(LinearLayout parent, String hint, int margin) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(rounded(PALE, 12));
        EditText field = input(hint, PASSWORD);
        field.setBackgroundColor(Color.TRANSPARENT);
        row.addView(field, new LinearLayout.LayoutParams(0, -2, 1));
        Icon toggle = new Icon(9, MINT);
        toggle.setFocusable(true);
        toggle.setBackground(ripple(Color.TRANSPARENT, 14));
        toggle.setContentDescription("Tampilkan " + hint.toLowerCase(ID));
        row.addView(toggle, new LinearLayout.LayoutParams(dp(48), dp(48)));
        toggle.setOnClickListener(view -> {
            boolean show = field.getTransformationMethod() instanceof PasswordTransformationMethod;
            int start = field.getSelectionStart();
            int end = field.getSelectionEnd();
            field.setTransformationMethod(show ? null : PasswordTransformationMethod.getInstance());
            if (start >= 0 && end >= 0) field.setSelection(start, end);
            toggle.setKind(show ? 10 : 9);
            toggle.setContentDescription((show ? "Sembunyikan " : "Tampilkan ") + hint.toLowerCase(ID));
        });
        add(parent, row, margin);
        return field;
    }

    private LinearLayout card(LinearLayout parent, int color, int margin) {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(rounded(color, 10));
        add(parent, card, margin);
        return card;
    }

    private void frame(String title, boolean navigation) {
        updateHomeBalance = null;
        lastHistoryDay = null;
        savingGoalOrder = false;
        screen++;
        backAction = null;
        root = column();
        root.setBackgroundColor(BACKGROUND);
        setContentView(root);
        TextView header = label(title, 28, INK, true);
        header.setLetterSpacing(-0.035f);
        header.setPadding(dp(20), dp(20), dp(20), dp(8));
        add(root, header, 0);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        body = column();
        body.setPadding(dp(20), dp(12), dp(20), dp(24));
        scroll.addView(body);
        if (!navigation) return;
        LinearLayout nav = new LinearLayout(this);
        nav.setBackgroundColor(SURFACE);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(dp(4), dp(4), dp(4), dp(4));
        for (int index = 0; index < NAV_DESTINATIONS.length; index++) {
            int destination = NAV_DESTINATIONS[index];
            boolean action = destination == ADD;
            boolean selected = tab == destination;
            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);
            item.setSelected(selected);
            item.setBackground(ripple(Color.TRANSPARENT, 16));
            item.setContentDescription(action ? "Tambah tabungan" : NAV_LABELS[index]);
            item.setFocusable(true);
            Icon icon = new Icon(destination, action ? Color.WHITE : selected ? MINT : MUTED);
            if (action) icon.setBackground(rounded(PALE, 10));
            else if (selected) icon.setBackground(rounded(PALE, 12));
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            item.addView(icon, new LinearLayout.LayoutParams(dp(action ? 37 : 43), dp(33)));
            TextView name = label(NAV_LABELS[index], 11, selected || action ? MINT : MUTED, true);
            name.setMaxLines(1);
            name.setGravity(Gravity.CENTER);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams caption = new LinearLayout.LayoutParams(-1, -2);
            caption.topMargin = dp(3);
            item.addView(name, caption);
            name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            nav.addView(item, new LinearLayout.LayoutParams(0, dp(60), 1));
            item.setOnClickListener(view -> {
                if (action) deposit();
                else if (!selected) loadTab(destination);
            });
        }
        divide(root);
        add(root, nav, 0);
    }

    private void saveSession(String value) {
        if (!value.equals(token)) {
            lastHomeBalance = -1;
        }
        token = value;
        getPreferences(MODE_PRIVATE).edit().putString("session", value).apply();
    }

    private void login() {
        frame(getString(R.string.app_name), false);
        LinearLayout form = card(body, SURFACE, 0);
        add(form, label("Masuk", 22, INK, true), 0);
        EditText email = input("Email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        add(form, email, 18);
        EditText password = passwordField(form, "Kata sandi", 10);
        Button submit = button("Masuk", true);
        add(form, submit, 16);
        submit.setOnClickListener(view -> {
            if (email.length() == 0) { email.setError("Masukkan email."); return; }
            if (password.length() == 0) { password.setError("Masukkan kata sandi."); return; }
            hideKeyboard(password);
            request("/login", payload("email", email.getText().toString(), "password", password.getText().toString()),
                submit, result -> {
                    saveSession(result.optString("token"));
                    loadTab(HOME);
                }, this::toast);
        });
        Button register = button("Buat akun", false);
        add(form, register, 8);
        register.setOnClickListener(view -> register());
    }

    private void register() {
        frame("Buat akun", false);
        backAction = this::login;
        LinearLayout form = card(body, SURFACE, 0);
        EditText email = input("Email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        add(form, email, 0);
        EditText password = passwordField(form, "Kata sandi", 8);
        EditText confirmation = passwordField(form, "Ulangi kata sandi", 8);
        Button submit = button("Daftar", true);
        add(form, submit, 14);
        submit.setOnClickListener(view -> {
            String address = email.getText().toString().trim();
            String secret = password.getText().toString();
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) { email.setError("Masukkan email yang valid."); return; }
            if (secret.codePointCount(0, secret.length()) < 8) { password.setError("Minimal 8 karakter."); return; }
            if (!secret.contentEquals(confirmation.getText())) { confirmation.setError("Kata sandi berbeda."); return; }
            hideKeyboard(confirmation);
            request("/register", payload("email", address, "password", secret), submit, result -> {
                saveSession(result.optString("token"));
                loadTab(HOME);
            }, this::toast);
        });
        Button back = button("Kembali ke masuk", false);
        add(form, back, 8);
        back.setOnClickListener(view -> login());
    }

    private void loadTab(int destination) {
        tab = destination;
        frame(tab == HOME ? getString(R.string.app_name) : TITLES[tab], true);
        if (tab == PROFILE) { profile(); return; }
        if (tab == CELENGAN) {
            collectionTabs();
            if (collectionTab == HISTORY) { history(0); return; }
        }
        TextView loading = label("Memuat tabungan…", 15, MUTED, false);
        add(body, loading, 0);
        request("/savings", null, null, result -> {
            body.removeView(loading);
            switch (destination) {
                case HOME -> home(result);
                case CELENGAN -> collection(result);
                case TARGET -> target(result);
                default -> throw new IllegalArgumentException("Tab tidak dikenal");
            }
        }, message -> retry(loading, message, () -> loadTab(destination)));
    }

    private void collectionTabs() {
        LinearLayout segments = new LinearLayout(this);
        segments.setBackground(rounded(PALE, 15));
        segments.setPadding(dp(4), dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams group = new LinearLayout.LayoutParams(-1, -2);
        group.setMargins(dp(20), dp(3), dp(20), dp(5));
        root.addView(segments, 1, group);
        for (int destination : new int[] {CELENGAN, HISTORY}) {
            boolean selected = collectionTab == destination;
            Button segment = button(destination == CELENGAN ? "Isi Celengan" : "Riwayat", false);
            segment.setSelected(selected);
            segment.setGravity(Gravity.CENTER);
            segment.setMinHeight(0);
            segment.setMinimumHeight(0);
            segment.setPadding(dp(4), 0, dp(4), 0);
            segment.setTextColor(selected ? MINT : MUTED);
            segment.setBackground(ripple(selected ? SURFACE : Color.TRANSPARENT, 12));
            segments.addView(segment, new LinearLayout.LayoutParams(0, dp(44), 1));
            segment.setOnClickListener(view -> {
                if (selected) return;
                collectionTab = destination;
                loadTab(CELENGAN);
            });
        }
    }

    private void home(JSONObject data) {
        long total = data.optLong("total");
        long goal = data.optLong("target");
        LinearLayout hero = card(body, SURFACE, 0);
        add(hero, label("Total tabungan", 15, MUTED, false), 0);
        BalanceReveal balance = new BalanceReveal(this);
        balance.setText(rupiah(total));
        balance.setTextSize(36);
        balance.setTextColor(MINT);
        balance.setTypeface(displayFont);
        add(hero, balance, 3);
        if (lastHomeBalance < 0) balance.reveal();
        else if (total > lastHomeBalance) balance.revealIncrease(lastHomeBalance, total);
        lastHomeBalance = total;
        Button deposit = button("+ Tambah tabungan", true);
        add(hero, deposit, 16);
        deposit.setOnClickListener(view -> deposit());

        add(body, label("Progres semua target", 20, INK, true), 23);
        LinearLayout overview = card(body, SURFACE, 9);
        TextView summaryPercent = label("", 21, MINT, true);
        ProgressBar summaryProgress = progress(total, goal);
        TextView summaryAmount = label("", 14, MUTED, false);
        TextView summaryStatus = label("", 13, MUTED, false);
        if (goal > 0) {
            add(overview, summaryPercent, 0);
            add(overview, summaryProgress, 9);
            add(overview, summaryAmount, 7);
            add(overview, summaryStatus, 3);
        } else {
            add(overview, label("Belum ada target", 17, INK, true), 0);
        }
        Button target = button(goal > 0 ? "Lihat target" : "Buat target", false);
        add(overview, target, 12);
        target.setOnClickListener(view -> loadTab(TARGET));
        var goalUpdates = new ArrayList<LongConsumer>();
        addHomeGoals(data.optJSONArray("targets"), total, goalUpdates);
        updateHomeBalance = updated -> {
            if (updated != lastHomeBalance) balance.revealIncrease(lastHomeBalance, updated);
            lastHomeBalance = updated;
            if (goal > 0) {
                int percent = progressPercent(updated, goal);
                summaryPercent.setText(percent + "% terkumpul");
                summaryProgress.setProgress(percent, ValueAnimator.areAnimatorsEnabled());
                summaryAmount.setText(rupiah(updated) + " dari " + rupiah(goal));
                summaryStatus.setText(updated >= goal ? "Total target tercapai" : "Kurang " + rupiah(goal - updated));
            }
            for (LongConsumer update : goalUpdates) update.accept(updated);
        };
        updateHomeBalance.accept(total);
    }

    private void addHomeGoals(JSONArray goals, long balance, ArrayList<LongConsumer> goalUpdates) {
        if (goals == null || goals.length() == 0) return;
        add(body, label("Rincian target", 20, INK, true), 19);
        if (goals.length() > 1) {
            add(body, label("Saldo dihitung untuk tiap target sesuai urutan daftar.", 13, MUTED, false), 4);
        }
        long preceding = 0;
        for (int index = 0; index < goals.length(); index++) {
            JSONObject goal = goals.optJSONObject(index);
            if (goal == null || goal.optLong("amount") <= 0) continue;
            long amount = goal.optLong("amount");
            long priorTargets = preceding;
            long funded = Math.min(amount, Math.max(0, balance - priorTargets));
            preceding += Math.min(amount, Long.MAX_VALUE - preceding);
            LinearLayout entry = card(body, SURFACE, 9);
            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);
            titleRow.addView(label(goal.optString("title"), 17, INK, true), new LinearLayout.LayoutParams(0, -2, 1));
            TextView percent = label(progressPercent(funded, amount) + "%", 16, MINT, true);
            percent.setPadding(dp(8), 0, 0, 0);
            titleRow.addView(percent);
            add(entry, titleRow, 0);
            ProgressBar bar = progress(funded, amount);
            TextView amountLabel = label(rupiah(funded) + " dari " + rupiah(amount), 13, MUTED, false);
            add(entry, bar, 8);
            add(entry, amountLabel, 6);
            goalUpdates.add(updated -> {
                long allocated = Math.min(amount, Math.max(0, updated - priorTargets));
                int value = progressPercent(allocated, amount);
                percent.setText(value + "%");
                bar.setProgress(value, ValueAnimator.areAnimatorsEnabled());
                amountLabel.setText(rupiah(allocated) + " dari " + rupiah(amount));
            });
        }
    }

    private void collection(JSONObject data) {
        JSONObject counts = data.optJSONObject("counts");
        LinearLayout summary = card(body, MINT, 0);
        summary.setBackground(rounded(MINT, 16));
        summary.setMinimumHeight(dp(156));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(label(getString(R.string.app_name), 20, BACKGROUND, true), new LinearLayout.LayoutParams(0, -2, 1));
        Icon chip = new Icon(11, BACKGROUND);
        chip.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        top.addView(chip, new LinearLayout.LayoutParams(dp(32), dp(28)));
        add(summary, top, 0);
        add(summary, label("Nilai isi celengan", 14, 0xff25403a, false), 24);
        add(summary, label(rupiah(data.optLong("total")), 32, BACKGROUND, true), 4);
        Button adjust = button("Adjustment · Ambil uang", false);
        add(body, adjust, 10);
        adjust.setOnClickListener(view -> movementSheet(counts == null ? new JSONObject() : counts));
        LinearLayout list = card(body, SURFACE, 12);
        for (int denomination : DENOMINATIONS) {
            if (list.getChildCount() > 0) divide(list);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(56));
            row.addView(label(denominationLabel(denomination), 15, INK, true), new LinearLayout.LayoutParams(0, -2, 1));
            long quantity = counts == null ? 0 : counts.optLong(Integer.toString(denomination));
            TextView count = label(number(quantity) + (denomination == 1001 ? " keping" : " lembar"), 14, MUTED, false);
            count.setGravity(Gravity.END);
            row.addView(count);
            add(list, row, 0);
        }
    }

    private void divide(LinearLayout parent) {
        View line = new View(this);
        line.setBackgroundColor(DIVIDER);
        parent.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
    }

    private void deposit() {
        movementSheet(null);
    }

    private void movementSheet(JSONObject available) {
        boolean withdrawal = available != null;
        Dialog dialog = new Dialog(this);
        LinearLayout sheet = column();
        sheet.setPadding(dp(20), dp(18), dp(20), dp(22));
        sheet.setBackground(rounded(SURFACE, 16));
        dialog.setContentView(sheet);
        add(sheet, label(withdrawal ? "Ambil uang" : "Tambah tabungan", 23, INK, true), 0);
        if (withdrawal) add(sheet, label("Tekan − untuk memilih jumlah yang diambil.", 14, MUTED, false), 4);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout rows = column();
        scroll.addView(rows);
        int rowHeight = dp(withdrawal ? 56 : 50);
        LinearLayout.LayoutParams listSize = new LinearLayout.LayoutParams(-1,
            Math.min(DENOMINATIONS.length * rowHeight, (int) (getResources().getDisplayMetrics().heightPixels * 0.48f)));
        listSize.topMargin = dp(8);
        sheet.addView(scroll, listSize);

        int[] counts = new int[DENOMINATIONS.length];
        long[] total = {0};
        boolean[] saving = {false};
        String[] requestId = {java.util.UUID.randomUUID().toString()};
        String totalLabel = withdrawal ? "Total pengambilan " : "Total ";
        TextView subtotal = label(totalLabel + rupiah(0), 18, MINT, true);
        TextView readableSubtotal = label("", 14, MUTED, false);
        readableSubtotal.setVisibility(View.GONE);
        Button save = button(withdrawal ? "Simpan pengambilan" : "Simpan setoran", true);
        save.setEnabled(false);
        save.setAlpha(0.55f);
        for (int index = 0; index < DENOMINATIONS.length; index++) {
            int choice = index;
            int denomination = DENOMINATIONS[index];
            String name = denominationLabel(denomination).replace("Rp", "Rp ");
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            rows.addView(row, new LinearLayout.LayoutParams(-1, rowHeight));
            LinearLayout details = column();
            row.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
            add(details, label(name, 15, INK, true), 0);
            long stock = withdrawal ? available.optLong(Integer.toString(denomination)) : 100_000;
            int limit = (int) Math.max(0, Math.min(100_000, stock));
            if (withdrawal) add(details, label("Tersedia " + number(stock), 12, MUTED, false), 1);
            Button minus = stepButton("−", (withdrawal ? "Ambil " : "Kurangi ") + name);
            Button plus = stepButton("+", (withdrawal ? "Batalkan pengambilan " : "Tambah ") + name);
            setStepperEnabled(minus, withdrawal && limit > 0);
            setStepperEnabled(plus, !withdrawal);
            row.addView(minus, new LinearLayout.LayoutParams(dp(48), dp(48)));
            TextView quantity = label("0", 15, INK, true);
            quantity.setGravity(Gravity.CENTER);
            quantity.setContentDescription(name + ", jumlah 0");
            row.addView(quantity, new LinearLayout.LayoutParams(dp(48), -1));
            row.addView(plus, new LinearLayout.LayoutParams(dp(48), dp(48)));
            View.OnClickListener step = view -> {
                if (saving[0]) return;
                int delta = (view == plus) == withdrawal ? -1 : 1;
                counts[choice] += delta;
                requestId[0] = java.util.UUID.randomUUID().toString();
                String prefix = withdrawal && counts[choice] > 0 ? "−" : "";
                quantity.setText(prefix + number(counts[choice]));
                quantity.setContentDescription(name + ", jumlah " + number(counts[choice]));
                setStepperEnabled(minus, withdrawal ? counts[choice] < limit : counts[choice] > 0);
                setStepperEnabled(plus, withdrawal ? counts[choice] > 0 : counts[choice] < limit);
                total[0] += delta * (denomination == 1001 ? 1000L : denomination);
                subtotal.setText(totalLabel + rupiah(total[0]));
                if (withdrawal) {
                    readableSubtotal.setText(compactAmount(total[0]));
                    readableSubtotal.setVisibility(total[0] >= 1_000 ? View.VISIBLE : View.GONE);
                }
                save.setEnabled(total[0] > 0);
                save.setAlpha(save.isEnabled() ? 1f : 0.55f);
            };
            minus.setOnClickListener(step);
            plus.setOnClickListener(step);
        }

        add(sheet, subtotal, 12);
        if (withdrawal) add(sheet, readableSubtotal, 2);
        add(sheet, save, 10);
        save.setOnClickListener(view -> {
            JSONArray items = new JSONArray();
            for (int index = 0; index < counts.length; index++) {
                if (counts[index] > 0) items.put(payload("denomination", DENOMINATIONS[index], "quantity", counts[index]));
            }
            long amount = total[0];
            saving[0] = true;
            dialog.setCancelable(false);
            request(withdrawal ? "/adjustment" : "/deposit/batch", payload("request_id", requestId[0], "items", items), save,
                result -> {
                    dialog.dismiss();
                    if (withdrawal) {
                        loadTab(tab);
                        toast("Pengambilan tersimpan.");
                    } else {
                        showDepositSuccess(amount, this::refreshAfterDeposit);
                    }
                }, message -> {
                    dialog.setCancelable(true);
                    saving[0] = false;
                    toast(message);
                });
        });
        showSheet(dialog);
    }

    private void refreshAfterDeposit() {
        if (tab != HOME || updateHomeBalance == null) {
            loadTab(tab);
            return;
        }
        request("/savings", null, null, result -> {
            if (updateHomeBalance != null) updateHomeBalance.accept(result.optLong("total"));
        }, this::toast);
    }

    private void setStepperEnabled(Button button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
    }

    private Button stepButton(String text, String description) {
        Button button = button(text, false);
        button.setTextSize(20);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setContentDescription(description);
        return button;
    }

    private void showDepositSuccess(long amount, Runnable refresh) {
        Dialog dialog = new Dialog(this);
        LinearLayout content = column();
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(20));
        content.setBackground(rounded(SURFACE, 16));
        DepositArtwork illustration = new DepositArtwork(this, displayFont);
        content.addView(illustration, new LinearLayout.LayoutParams(-1, dp(218)));
        TextView title = label("Setoran tersimpan", 20, INK, true);
        title.setGravity(Gravity.CENTER);
        add(content, title, 0);
        TextView value = label("+" + rupiah(amount), 20, MINT, true);
        value.setGravity(Gravity.CENTER);
        add(content, value, 4);
        dialog.setContentView(content);
        dialog.show();
        activeDialog = dialog;
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setLayout(Math.min(dp(300), getResources().getDisplayMetrics().widthPixels - dp(32)), -2);
        ValueAnimator animation = ValueAnimator.ofFloat(0f, 1f);
        animation.setDuration(1650);
        animation.setInterpolator(new android.view.animation.LinearInterpolator());
        animation.addUpdateListener(valueAnimator -> illustration.setPhase((float) valueAnimator.getAnimatedValue()));
        Runnable close = dialog::dismiss;
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animator) {
                if (activeDialog == dialog && dialog.isShowing()) illustration.postDelayed(close, 850);
            }
        });
        dialog.setOnDismissListener(view -> {
            if (activeDialog == dialog) activeDialog = null;
            animation.cancel();
            illustration.removeCallbacks(close);
            if (!isFinishing() && !isDestroyed()) refresh.run();
        });
        if (ValueAnimator.areAnimatorsEnabled()) animation.start();
        else illustration.postDelayed(close, 1100);
    }


    private void history(long before) {
        TextView loading = label("Memuat riwayat…", 15, MUTED, false);
        add(body, loading, 10);
        String path = before == 0 ? "/history/sessions" : "/history/sessions?before=" + before;
        request(path, null, null, result -> {
            body.removeView(loading);
            JSONArray entries = result.optJSONArray("entries");
            if (entries == null || entries.length() == 0) {
                if (before == 0) add(body, label("Belum ada transaksi.", 16, MUTED, false), 8);
                return;
            }
            for (int index = 0; index < entries.length(); index++) {
                JSONObject entry = entries.optJSONObject(index);
                var dateTime = Instant.ofEpochSecond(entry.optLong("created_at")).atZone(ZoneId.systemDefault());
                LocalDate day = dateTime.toLocalDate();
                if (!day.equals(lastHistoryDay)) {
                    add(body, label(HISTORY_DAY.format(day), 15, MUTED, true), lastHistoryDay == null ? 0 : 20);
                    lastHistoryDay = day;
                }
                LinearLayout item = card(body, SURFACE, 8);
                LinearLayout line = new LinearLayout(this);
                line.setGravity(Gravity.CENTER_VERTICAL);
                add(item, line, 0);
                long amount = entry.optLong("amount");
                boolean withdrawal = amount < 0;
                int accent = withdrawal ? WARNING : MINT;
                Icon marker = new Icon(withdrawal ? 8 : 6, accent);
                marker.setBackground(rounded(withdrawal ? WARNING_SURFACE : PALE, 12));
                line.addView(marker, new LinearLayout.LayoutParams(dp(36), dp(36)));
                LinearLayout details = column();
                LinearLayout.LayoutParams detailSize = new LinearLayout.LayoutParams(0, -2, 1);
                detailSize.leftMargin = dp(10);
                line.addView(details, detailSize);
                add(details, label(withdrawal ? "Pengambilan" : "Setoran", 15, INK, true), 0);
                add(details, label(HISTORY_TIME.format(dateTime), 13, MUTED, false), 4);
                TextView credit = label((withdrawal ? "−" : "+") + rupiah(Math.abs(amount)), 20, accent, true);
                credit.setGravity(Gravity.END);
                line.addView(credit, new LinearLayout.LayoutParams(-2, -2));
                JSONArray pieces = entry.optJSONArray("items");
                if (pieces == null) continue;
                LinearLayout breakdown = column();
                add(item, breakdown, 12);
                divide(breakdown);
                long notes = 0;
                long coins = 0;
                for (int pieceIndex = 0; pieceIndex < pieces.length(); pieceIndex++) {
                    JSONObject piece = pieces.optJSONObject(pieceIndex);
                    int denomination = piece.optInt("denomination");
                    long count = Math.abs(piece.optLong("quantity"));
                    if (denomination == 1001) coins += count;
                    else notes += count;
                    LinearLayout row = new LinearLayout(this);
                    row.addView(label(denominationLabel(denomination), 14, INK, false), new LinearLayout.LayoutParams(0, -2, 1));
                    row.addView(label(number(count) + (denomination == 1001 ? " keping" : " lembar"), 14, INK, true));
                    add(breakdown, row, pieceIndex == 0 ? 10 : 4);
                }
                String quantity = notes > 0 ? number(notes) + " lembar" : "";
                if (coins > 0) quantity += (notes > 0 ? " · " : "") + number(coins) + " keping";
                add(item, label(quantity, 13, MUTED, true), 7);
            }
            if (result.optBoolean("more")) {
                long next = entries.optJSONObject(entries.length() - 1).optLong("id");
                Button more = button("Muat riwayat berikutnya", false);
                add(body, more, 12);
                more.setOnClickListener(view -> { body.removeView(more); history(next); });
            }
        }, message -> retry(loading, message, () -> history(before)));
    }

    private void profile() {
        TextView loading = label("Memuat profil…", 15, MUTED, false);
        add(body, loading, 0);
        request("/profile", null, null, result -> {
            body.removeView(loading);
            profileDetails(result);
        }, message -> retry(loading, message, () -> loadTab(PROFILE)));
    }

    private void profileDetails(JSONObject profile) {
        LinearLayout account = card(body, SURFACE, 0);
        Icon avatar = new Icon(PROFILE, MINT);
        avatar.setBackground(rounded(PALE, 10));
        account.addView(avatar, new LinearLayout.LayoutParams(dp(42), dp(39)));
        add(account, label("Email", 14, MUTED, false), 10);
        add(account, label(profile.optString("email"), 17, INK, true), 4);
        if (profile.optBoolean("is_admin")) {
            Button analytics = button("Analytics pengguna", true);
            add(body, analytics, 14);
            analytics.setOnClickListener(view -> analytics());
        }
        Button change = button("Ganti kata sandi", false);
        add(body, change, 14);
        change.setOnClickListener(view -> changePassword());
        Button reset = button("Reset celengan", false);
        reset.setBackground(ripple(WARNING_SURFACE, 16));
        reset.setTextColor(WARNING);
        add(body, reset, 8);
        reset.setOnClickListener(view -> resetSavings());
        Button logout = button("Keluar", false);
        add(body, logout, 8);
        logout.setOnClickListener(view -> request("/logout", payload(), logout, result -> {
            saveSession("");
            login();
        }, this::toast));
    }

    private void resetSavings() {
        Dialog dialog = new Dialog(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout sheet = column();
        sheet.setBackground(rounded(SURFACE, 16));
        sheet.setPadding(dp(20), dp(18), dp(20), dp(22));
        scroll.addView(sheet);
        dialog.setContentView(scroll);
        add(sheet, label("Reset celengan", 23, INK, true), 0);
        add(sheet, label("Saldo akan kembali ke Rp0 dan semua riwayat setoran akun ini akan dihapus. Target tabungan tetap tersimpan.", 15, MUTED, false), 8);
        EditText password = passwordField(sheet, "Kata sandi saat ini", 12);
        Button confirm = destructiveButton("Reset celengan");
        Button cancel = button("Batal", false);
        actionRow(sheet, confirm, cancel);
        cancel.setOnClickListener(view -> dialog.dismiss());
        confirm.setOnClickListener(view -> {
            if (password.length() == 0) { password.setError("Masukkan kata sandi."); return; }
            String secret = password.getText().toString();
            hideKeyboard(password);
            dialog.dismiss();
            confirmDestructive("Reset celengan sekarang?",
                "Saldo dan riwayat transaksi yang dihapus tidak bisa dikembalikan.",
                "Reset permanen", "/reset", payload("password", secret), () -> {
                    toast("Celengan berhasil direset.");
                    loadTab(PROFILE);
                });
        });
        showSheet(dialog);
    }

    private Button destructiveButton(String title) {
        Button button = button(title, false);
        button.setBackground(ripple(WARNING_SURFACE, 10));
        button.setTextColor(WARNING);
        return button;
    }

    private void actionRow(LinearLayout parent, Button left, Button right) {
        LinearLayout row = new LinearLayout(this);
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams rightSize = new LinearLayout.LayoutParams(0, -2, 1);
        rightSize.leftMargin = dp(8);
        row.addView(right, rightSize);
        add(parent, row, 12);
    }

    private void confirmDestructive(String title, String message, String action, String path,
                                    JSONObject data, Runnable success) {
        Dialog dialog = new Dialog(this);
        LinearLayout panel = column();
        panel.setPadding(dp(16), dp(16), dp(16), dp(16));
        panel.setBackground(rounded(SURFACE, 16));
        dialog.setContentView(panel);
        add(panel, label(title, 23, INK, true), 0);
        add(panel, label(message, 15, MUTED, false), 8);
        Button confirm = destructiveButton(action);
        Button cancel = button("Batal", false);
        actionRow(panel, confirm, cancel);
        cancel.setOnClickListener(view -> dialog.dismiss());
        confirm.setOnClickListener(view -> {
            dialog.setCancelable(false);
            cancel.setEnabled(false);
            request(path, data, confirm, result -> {
                dialog.dismiss();
                success.run();
            }, error -> {
                dialog.setCancelable(true);
                cancel.setEnabled(true);
                toast(error);
            });
        });
        showSheet(dialog);
    }

    private void analytics() {
        frame("Analytics pengguna", true);
        backAction = () -> loadTab(PROFILE);
        Button back = button("Kembali ke profil", false);
        add(body, back, 0);
        back.setOnClickListener(view -> loadTab(PROFILE));
        TextView loading = label("Memuat analytics…", 15, MUTED, false);
        add(body, loading, 14);
        request("/analytics", null, null, result -> {
            body.removeView(loading);
            renderAnalytics(result);
        }, message -> retry(loading, message, this::analytics));
    }

    private void renderAnalytics(JSONObject stats) {
        LinearLayout overview = card(body, SURFACE, 14);
        add(overview, label("Total akun terdaftar", 15, MUTED, false), 0);
        add(overview, label(number(stats.optLong("total")), 34, MINT, true), 4);
        LinearLayout counts = card(body, SURFACE, 12);
        addMetric(counts, "Hari ini", stats.optLong("today"));
        addMetric(counts, "7 hari terakhir", stats.optLong("last_7_days"));
        addMetric(counts, "30 hari terakhir", stats.optLong("last_30_days"));
        long undated = stats.optLong("undated");
        if (undated > 0) {
            add(counts, label(number(undated) + " akun lama tanpa tanggal pendaftaran.", 13, MUTED, false), 10);
        }
        add(body, label("Pendaftaran harian", 20, INK, true), 19);
        add(body, label("7 hari terakhir · WIB", 13, MUTED, false), 3);
        JSONArray daily = stats.optJSONArray("daily");
        if (daily == null || daily.length() == 0) return;
        LinearLayout graph = card(body, SURFACE, 8);
        graph.setPadding(dp(14), dp(12), dp(14), dp(12));
        long max = 1;
        for (int index = 0; index < daily.length(); index++) {
            max = Math.max(max, daily.optJSONObject(index).optLong("count"));
        }
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd MMM", ID);
        for (int index = 0; index < daily.length(); index++) {
            JSONObject point = daily.optJSONObject(index);
            long count = point.optLong("count");
            String date = LocalDate.parse(point.optString("date")).format(format);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(label(date, 13, MUTED, false), new LinearLayout.LayoutParams(dp(62), -2));
            ProgressBar bar = progress(count, max);
            row.addView(bar, new LinearLayout.LayoutParams(0, dp(15), 1));
            bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            TextView value = label(number(count), 13, INK, true);
            value.setGravity(Gravity.END);
            value.setMinWidth(dp(32));
            row.addView(value, new LinearLayout.LayoutParams(-2, -2));
            add(graph, row, index == 0 ? 0 : 8);
        }
    }

    private void addMetric(LinearLayout parent, String caption, long count) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(label(caption, 15, MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(label(number(count), 17, INK, true), new LinearLayout.LayoutParams(-2, -2));
        add(parent, row, parent.getChildCount() == 0 ? 0 : 8);
    }

    private void changePassword() {
        Dialog dialog = new Dialog(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout sheet = column();
        sheet.setBackground(rounded(SURFACE, 16));
        sheet.setPadding(dp(20), dp(18), dp(20), dp(22));
        scroll.addView(sheet);
        dialog.setContentView(scroll);
        add(sheet, label("Ganti kata sandi", 23, INK, true), 0);
        EditText current = passwordField(sheet, "Kata sandi saat ini", 14);
        EditText next = passwordField(sheet, "Kata sandi baru", 8);
        EditText confirm = passwordField(sheet, "Ulangi kata sandi baru", 8);
        Button save = button("Simpan kata sandi", true);
        add(sheet, save, 14);
        save.setOnClickListener(view -> {
            String newPassword = next.getText().toString();
            if (current.length() == 0) { current.setError("Masukkan kata sandi saat ini."); return; }
            if (newPassword.length() < 8) { next.setError("Minimal 8 karakter."); return; }
            if (!newPassword.contentEquals(confirm.getText())) { confirm.setError("Kata sandi berbeda."); return; }
            hideKeyboard(confirm);
            dialog.setCancelable(false);
            request("/password", payload("current", current.getText().toString(), "new", newPassword),
                save, result -> {
                    dialog.dismiss();
                    saveSession("");
                    login();
                    toast("Kata sandi diganti. Silakan masuk kembali.");
                }, message -> {
                    dialog.setCancelable(true);
                    toast(message);
                });
        });
        showSheet(dialog);
    }

    private void target(JSONObject data) {
        long balance = data.optLong("total");
        long combined = data.optLong("target");
        LinearLayout summary = card(body, SURFACE, 0);
        add(summary, label("Total semua target", 15, MUTED, false), 0);
        add(summary, label(rupiah(combined), 30, MINT, true), 5);
        if (combined > 0) {
            add(summary, progress(balance, combined), 8);
            add(summary, label(rupiah(balance) + " terkumpul · " + progressPercent(balance, combined) + "%", 14, INK, false), 5);
        }
        Button create = button("+ Tambah target", true);
        add(body, create, 14);
        create.setOnClickListener(view -> goalForm(null));
        JSONArray goals = data.optJSONArray("targets");
        if (goals == null || goals.length() == 0) {
            add(body, label("Belum ada target.", 15, MUTED, false), 14);
            return;
        }
        boolean reorderable = goals.length() > 1;
        if (reorderable) add(body, label("Tahan pegangan lalu geser untuk mengatur prioritas.", 14, MUTED, false), 12);
        LinearLayout list = column();
        add(body, list, 0);
        for (int index = 0; index < goals.length(); index++) {
            JSONObject goal = goals.optJSONObject(index);
            LinearLayout entry = card(list, SURFACE, 10);
            entry.setTag(goal.optString("id"));
            LinearLayout heading = new LinearLayout(this);
            heading.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout details = column();
            heading.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
            add(details, label(goal.optString("title"), 18, INK, true), 0);
            add(details, label(rupiah(goal.optLong("amount")), 23, MINT, true), 4);
            Icon edit = new Icon(13, MINT);
            edit.setContentDescription("Edit target " + goal.optString("title"));
            edit.setTooltipText("Edit target");
            edit.setFocusable(true);
            edit.setBackground(ripple(Color.TRANSPARENT, 10));
            heading.addView(edit, new LinearLayout.LayoutParams(dp(48), dp(48)));
            edit.setOnClickListener(view -> goalForm(goal));
            if (reorderable) addGoalDragHandle(list, entry, heading, goal.optString("title"));
            add(entry, heading, 0);
        }
    }

    private void addGoalDragHandle(LinearLayout list, LinearLayout entry, LinearLayout heading, String title) {
        Icon handle = new Icon(12, MINT);
        handle.setContentDescription("Ubah prioritas " + title);
        handle.setTooltipText("Tahan dan geser");
        handle.setFocusable(true);
        handle.setBackground(ripple(Color.TRANSPARENT, 10));
        heading.addView(handle, new LinearLayout.LayoutParams(dp(48), dp(48)));
        handle.setOnLongClickListener(view -> !savingGoalOrder && entry.startDragAndDrop(
            ClipData.newPlainText("target", ""), new View.DragShadowBuilder(entry), entry, 0));
        handle.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                int index = list.indexOfChild(entry);
                if (index > 0) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(android.R.id.button1, "Naikkan prioritas"));
                if (index < list.getChildCount() - 1) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(android.R.id.button2, "Turunkan prioritas"));
            }

            @Override public boolean performAccessibilityAction(View host, int action, Bundle args) {
                if (action == android.R.id.button1 || action == android.R.id.button2) {
                    moveGoal(list, entry, list.indexOfChild(entry) + (action == android.R.id.button1 ? -1 : 1));
                    return true;
                }
                return super.performAccessibilityAction(host, action, args);
            }
        });
        entry.setOnDragListener((view, event) -> {
            if (!(event.getLocalState() instanceof View source) || source.getParent() != list) return false;
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_ENTERED -> entry.setBackground(rounded(PALE, 10));
                case DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> entry.setBackground(rounded(SURFACE, 10));
                case DragEvent.ACTION_DROP -> moveGoal(list, source, list.indexOfChild(entry));
                default -> { }
            }
            return true;
        });
    }

    private void moveGoal(LinearLayout list, View source, int destination) {
        int original = list.indexOfChild(source);
        if (savingGoalOrder || original < 0 || destination < 0 || destination >= list.getChildCount() || destination == original) return;
        var ids = new ArrayList<String>();
        for (int index = 0; index < list.getChildCount(); index++) ids.add((String) list.getChildAt(index).getTag());
        ids.add(destination, ids.remove(original));
        savingGoalOrder = true;
        request("/targets/order", payload("ids", new JSONArray(ids)), null, result -> {
            savingGoalOrder = false;
            list.removeView(source);
            list.addView(source, destination);
            toast("Prioritas target disimpan.");
        }, message -> {
            savingGoalOrder = false;
            toast(message);
        });
    }

    private void goalForm(JSONObject current) {
        Dialog dialog = new Dialog(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout form = column();
        form.setPadding(dp(20), dp(18), dp(20), dp(22));
        form.setBackground(rounded(SURFACE, 16));
        scroll.addView(form);
        dialog.setContentView(scroll);
        add(form, label(current == null ? "Tambah target" : "Edit target", 24, INK, true), 0);

        EditText title = input("Nama target", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText amount = input("Contoh 5.000.000", InputType.TYPE_CLASS_TEXT);
        amount.setRawInputType(InputType.TYPE_CLASS_NUMBER);
        TextView preview = label("", 14, MUTED, false);
        add(form, label("Nama target", 14, MUTED, true), 12);
        add(form, title, 4);
        add(form, label("Nominal target (rupiah)", 14, MUTED, true), 10);
        add(form, amount, 4);
        add(form, preview, 4);
        watchAmount(amount, preview);
        if (current != null) {
            title.setText(current.optString("title"));
            amount.setText(number(current.optLong("amount")));
        }
        String id = current == null ? java.util.UUID.randomUUID().toString() : current.optString("id");
        Button save = button("Simpan target", true);
        add(form, save, 12);
        TextView delete = label("Hapus target", 14, WARNING, true);
        if (current != null) {
            delete.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            delete.setMinHeight(dp(48));
            delete.setFocusable(true);
            add(form, delete, 8);
            delete.setOnClickListener(view -> {
                hideKeyboard(amount);
                dialog.dismiss();
                confirmDestructive("Hapus target?",
                    current.optString("title") + " akan dihapus dari daftar dan progres gabungan. Saldo celengan tetap tersimpan.",
                    "Hapus target", "/targets/delete", payload("id", id), () -> {
                        toast("Target dihapus.");
                        loadTab(TARGET);
                    });
            });
        }
        save.setOnClickListener(view -> {
            String name = title.getText().toString().trim();
            long value = amountValue(amount);
            if (name.isEmpty() || name.codePointCount(0, name.length()) > 80) { title.setError("Tuliskan nama target, maksimal 80 karakter."); return; }
            if (value <= 0 || value > 999_999_999_999L) { amount.setError("Masukkan Rp1–Rp999.999.999.999."); return; }
            hideKeyboard(amount);
            dialog.setCancelable(false);
            delete.setEnabled(false);
            request("/targets", payload("id", id, "title", name, "amount", value), save, result -> {
                dialog.dismiss();
                loadTab(TARGET);
            }, message -> {
                dialog.setCancelable(true);
                delete.setEnabled(true);
                toast(message);
            });
        });
        showSheet(dialog);
    }

    private void watchAmount(EditText field, TextView preview) {
        field.addTextChangedListener(new TextWatcher() {
            private boolean formatting;

            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {}

            @Override public void afterTextChanged(Editable editable) {
                if (formatting) return;
                String raw = editable.toString();
                int cursor = Math.max(0, field.getSelectionEnd());
                String digits = raw.replaceAll("[^0-9]", "");
                long value = amountValue(digits);
                String formatted = digits.isEmpty() ? "" : value >= 0 ? number(value) : digits;
                if (!raw.equals(formatted)) {
                    int beforeCursor = raw.substring(0, Math.min(cursor, raw.length())).replaceAll("[^0-9]", "").length();
                    formatting = true;
                    editable.replace(0, editable.length(), formatted);
                    int newCursor = 0;
                    while (newCursor < formatted.length() && beforeCursor > 0) {
                        if (Character.isDigit(formatted.charAt(newCursor))) beforeCursor--;
                        newCursor++;
                    }
                    field.setSelection(newCursor);
                    formatting = false;
                }
                preview.setText(value >= 1_000 ? "Rp " + compactAmount(value) : "");
                preview.setVisibility(value >= 1_000 ? View.VISIBLE : View.GONE);
            }
        });
        preview.setVisibility(View.GONE);
    }

    private static long amountValue(EditText field) {
        return amountValue(field.getText().toString().replace(".", ""));
    }

    private static long amountValue(String digits) {
        try { return Long.parseLong(digits); }
        catch (NumberFormatException ignored) { return -1; }
    }

    private static String compactAmount(long value) {
        NumberFormat decimal = NumberFormat.getNumberInstance(ID);
        decimal.setMaximumFractionDigits(3);
        if (value >= 1_000_000_000) return decimal.format(value / 1_000_000_000.0) + " miliar";
        if (value >= 1_000_000) return decimal.format(value / 1_000_000.0) + " juta";
        return decimal.format(value / 1_000.0) + " ribu";
    }

    private int progressPercent(long total, long goal) {
        if (goal <= 0) return 0;
        return (int) Math.min(100, Math.max(0, 100.0 * total / goal));
    }

    private ProgressBar progress(long total, long goal) {
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(MINT));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(PALE));
        progress.setProgress(progressPercent(total, goal));
        return progress;
    }

    private final class Icon extends View {
        private int kind;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        Icon(int kind, int color) {
            super(MainActivity.this);
            this.kind = kind;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.7f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        void setKind(int kind) {
            this.kind = kind;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float size = dp(kind == ADD ? 25 : 21);
            canvas.save();
            canvas.translate((getWidth() - size) / 2, (getHeight() - size) / 2);
            canvas.scale(size / 24, size / 24);
            switch (kind) {
                case HOME -> {
                    stroke(canvas, 3, 11, 12, 3.5f, 21, 11);
                    stroke(canvas, 5, 10, 5, 20, 10, 20, 10, 15, 14, 15, 14, 20, 19, 20, 19, 10);
                }
                case CELENGAN -> {
                    canvas.drawRoundRect(3, 8, 21, 21, 3, 3, paint);
                    stroke(canvas, 5, 8, 7, 4, 17, 4, 19, 8);
                    canvas.drawLine(9, 12, 15, 12, paint);
                }
                case HISTORY -> {
                    canvas.drawRoundRect(5, 3, 19, 21, 2, 2, paint);
                    canvas.drawLine(9, 8, 15, 8, paint);
                    canvas.drawLine(9, 12, 15, 12, paint);
                    canvas.drawLine(9, 16, 13, 16, paint);
                }
                case TARGET -> {
                    canvas.drawCircle(12, 12, 9, paint);
                    canvas.drawCircle(12, 12, 5, paint);
                    canvas.drawCircle(12, 12, 1, paint);
                }
                case PROFILE -> {
                    canvas.drawCircle(12, 7.5f, 3.5f, paint);
                    canvas.drawArc(4, 13, 20, 28, 182, 176, false, paint);
                }
                case ADD -> {
                    canvas.drawLine(6, 12, 18, 12, paint);
                    canvas.drawLine(12, 6, 12, 18, paint);
                }
                case 6 -> {
                    canvas.drawRoundRect(3, 6, 21, 18, 2, 2, paint);
                    canvas.drawCircle(12, 12, 2.5f, paint);
                    canvas.drawPoint(6, 12, paint);
                    canvas.drawPoint(18, 12, paint);
                }
                case 7 -> {
                    canvas.drawCircle(12, 12, 8, paint);
                    canvas.drawCircle(12, 12, 4.5f, paint);
                }
                case 8 -> canvas.drawLine(6, 12, 18, 12, paint);
                case 11 -> {
                    canvas.drawRoundRect(2, 5, 22, 19, 4, 4, paint);
                    canvas.drawLine(9, 5, 9, 19, paint);
                    canvas.drawLine(15, 5, 15, 19, paint);
                    canvas.drawLine(2, 12, 22, 12, paint);
                }
                case 12 -> {
                    for (int y = 6; y <= 18; y += 6) {
                        canvas.drawLine(7, y, 17, y, paint);
                    }
                }
                case 13 -> {
                    stroke(canvas, 4, 20, 5, 14, 16, 3, 21, 8, 10, 19, 4, 20);
                    canvas.drawLine(13, 6, 18, 11, paint);
                }
                case 9, 10 -> {
                    path.reset();
                    path.moveTo(2.5f, 12);
                    path.quadTo(12, 0, 21.5f, 12);
                    path.quadTo(12, 24, 2.5f, 12);
                    canvas.drawPath(path, paint);
                    canvas.drawCircle(12, 12, 3, paint);
                    if (kind == 10) canvas.drawLine(4, 4, 20, 20, paint);
                }
                default -> { }
            }
            canvas.restore();
        }

        private void stroke(Canvas canvas, float... points) {
            path.reset();
            path.moveTo(points[0], points[1]);
            for (int index = 2; index < points.length; index += 2) {
                path.lineTo(points[index], points[index + 1]);
            }
            canvas.drawPath(path, paint);
        }
    }

    private void showSheet(Dialog dialog) {
        activeDialog = dialog;
        dialog.setOnDismissListener(view -> {
            if (activeDialog == dialog) activeDialog = null;
        });
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setLayout(-1, -2);
        window.setGravity(Gravity.BOTTOM);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        window.setWindowAnimations(android.R.style.Animation_InputMethod);
    }

    private void hideKeyboard(View view) {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private void retry(TextView loading, String message, Runnable action) {
        loading.setText(message);
        Button retry = button("Coba lagi", false);
        add(body, retry, 8);
        retry.setOnClickListener(view -> {
            body.removeView(loading);
            body.removeView(retry);
            action.run();
        });
    }

    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }

    private static String number(long amount) { return NumberFormat.getIntegerInstance(ID).format(amount); }
    private static String rupiah(long amount) { return "Rp" + number(amount); }

    private static String denominationLabel(int denomination) {
        if (denomination == 1001) return "Rp1.000 koin";
        if (denomination == 1000) return "Rp1.000 kertas";
        return rupiah(denomination);
    }

    private static JSONObject payload(Object... fields) {
        JSONObject result = new JSONObject();
        try {
            for (int index = 0; index < fields.length; index += 2) {
                result.put((String) fields[index], fields[index + 1]);
            }
        } catch (org.json.JSONException error) { throw new IllegalArgumentException(error); }
        return result;
    }

    private interface Success { void accept(JSONObject result); }
    private interface Failure { void accept(String error); }

    private void request(String path, JSONObject payload, Button busy, Success success, Failure failure) {
        if (busy != null) busy.setEnabled(false);
        long origin = screen;
        String session = token;
        network.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(API + path).openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(10_000);
                connection.setReadTimeout(12_000);
                if (!session.isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + session);
                if (payload != null) {
                    connection.setRequestMethod("POST");
                    connection.setDoOutput(true);
                    connection.setRequestProperty("Content-Type", "application/json");
                    try (var stream = connection.getOutputStream()) {
                        stream.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                    }
                }
                int status = connection.getResponseCode();
                JSONObject result;
                try (var stream = status < 400 ? connection.getInputStream() : connection.getErrorStream()) {
                    var bytes = new java.io.ByteArrayOutputStream();
                    if (stream != null) {
                        byte[] buffer = new byte[4096];
                        int length;
                        while ((length = stream.read(buffer)) != -1) bytes.write(buffer, 0, length);
                    }
                    try {
                        result = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
                    } catch (org.json.JSONException error) {
                        result = null;
                    }
                }
                JSONObject response = result;
                complete(origin, busy, () -> {
                    if (status == 401 && !path.equals("/login")) {
                        if (activeDialog != null) activeDialog.dismiss();
                        View focused = getCurrentFocus();
                        if (focused != null) hideKeyboard(focused);
                        saveSession("");
                        login();
                        toast("Sesi habis. Silakan masuk kembali.");
                    } else if (status >= 200 && status < 300 && response != null) {
                        success.accept(response);
                    } else {
                        failure.accept(response == null ? "Server tabungan belum dapat digunakan."
                            : response.optString("error", "Permintaan gagal."));
                    }
                });
            } catch (Exception error) {
                complete(origin, busy, () -> failure.accept("Tidak dapat terhubung ke server tabungan."));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void complete(long origin, Button busy, Runnable action) {
        runOnUiThread(() -> {
            if (isDestroyed() || isFinishing() || screen != origin) return;
            if (busy != null) busy.setEnabled(true);
            action.run();
        });
    }
}
