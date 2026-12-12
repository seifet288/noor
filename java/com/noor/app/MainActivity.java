package com.noor.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private FrameLayout host;
    private LinearLayout navBar;
    private final List<Screen> stack = new ArrayList<>();
    private int currentTab = 0;
    private TextView[] navLabels;
    private ImageView[] navIcons;
    private View[] navDots;

    private static final int[] TAB_ICONS = {R.drawable.ic_home, R.drawable.ic_quran, Flags.SHOW_REELS ? R.drawable.ic_reels : R.drawable.ic_stories, R.drawable.ic_adhkar, R.drawable.ic_more, R.drawable.ic_fasting};
    private static final String[] TAB_NAMES = {"الرئيسية", "القرآن", "قصص الأنبياء", "الأذكار", "المزيد", "الصيام"};
    private static final int[] TAB_IDS = {0, 1, 2, 5, 3, 4};

    @Override
    protected void onCreate(Bundle b) {
        Palette.apply(App.I.prefs.isDarkMode(this));
        super.onCreate(b);
        getWindow().setStatusBarColor(Palette.primaryDeep);
        getWindow().setNavigationBarColor(Palette.navBg);
        if (Build.VERSION.SDK_INT >= 23) {
            View dv = getWindow().getDecorView();
            dv.setSystemUiVisibility(0);
        }
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        host = new FrameLayout(this);
        root.addView(host, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        navBar = buildNav();
        root.addView(navBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 62)));

        setContentView(root);

        Intent intent = getIntent();
        int startTab = intent != null ? intent.getIntExtra("tab", 0) : 0;
        setTab(startTab, false);
        openFromIntent(intent);
        maybeShowSetup();
        if (App.I.prefs.setupDone() && !App.I.prefs.cityChosen() && !App.I.prefs.useGps()) {
            push(new CityPickerScreen(this, null, false));
        }
        TouchSound.init(this);
        Notifications.ensureChannels(this);
        Notifications.scheduleAll(this);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 4301);
        }
    }


    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 4201) {
            boolean granted = grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            LocationHelper.onPermissionResult(this, granted);
        }
        // The permission dialog does not pause and resume the activity, so the setup screen
        // has to be told to re-read the state or it keeps showing the old one.
        refreshTopScreen();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // Some phones do not call onResume when you come back from a system settings page.
        if (hasFocus) refreshTopScreen();
    }

    private void refreshTopScreen() {
        refreshSetupScreens();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null) {
            // Only a tab deep link resets the stack; an adhan tap must not throw away
            // the screen the user was on.
            if (intent.hasExtra("tab")) setTab(intent.getIntExtra("tab", 0), false);
            openFromIntent(intent);
        }
    }

    /** First launch (or a permission still missing): show what needs enabling, in one place. */
    private void maybeShowSetup() {
        boolean notifMissing = Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (App.I.prefs.setupDone() && !notifMissing) return;
        if (!stack.isEmpty() && stack.get(stack.size() - 1) instanceof SetupScreen) return;
        push(new SetupScreen(this));
    }

    /** The adhan notification opens the prayer times screen. */
    private void openFromIntent(Intent intent) {
        if (intent == null) return;
        String screen = intent.getStringExtra("screen");
        if ("prayer_times".equals(screen)) {
            push(new PrayerTimesScreen(this));
            intent.removeExtra("screen");
        } else if ("update".equals(screen)) {
            push(new UpdateScreen(this));
            intent.removeExtra("screen");
        }
        // The adhkar reminders open straight on the adhkar screen.
        String open = intent.getStringExtra("open");
        if (open != null && open.startsWith("adhkar")) {
            push(new AdhkarScreen(this));
            intent.removeExtra("open");
        }
    }

    private LinearLayout buildNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(Palette.navBg);
        nav.setElevation(Ui.dpf(this, 12));
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
        navLabels = new TextView[TAB_NAMES.length];
        navIcons = new ImageView[TAB_NAMES.length];
        navDots = new View[TAB_NAMES.length];
        for (int k = 0; k < TAB_IDS.length; k++) {
            final int idx = TAB_IDS[k];
            final int i = idx;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            item.setClickable(true);
            item.setBackground(Ui.rippleDrawable(this, null, Ui.alpha(Palette.gold, 0.18f)));

            ImageView ic = Ui.icon(this, TAB_ICONS[i], Palette.textMuted, TAB_NAMES.length >= 6 ? 21 : 23);
            item.addView(ic);
            TextView label = Ui.t(this, TAB_NAMES[i], TAB_NAMES.length >= 6 ? 9.5f : 10.5f, Palette.textMuted, Fonts.ui(this));
            label.setPadding(0, Ui.dp(this, 3), 0, 0);
            label.setSingleLine(true);
            label.setGravity(Gravity.CENTER);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            if (Build.VERSION.SDK_INT >= 26) {
                // Six tabs on a narrow screen: shrink the label instead of cutting the name.
                label.setAutoSizeTextTypeUniformWithConfiguration(7, 10, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            }
            item.addView(label, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            View dot = new View(this);
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(Ui.dp(this, 4), Ui.dp(this, 4));
            dp.topMargin = Ui.dp(this, 3);
            dot.setLayoutParams(dp);
            dot.setBackground(Ui.bg(Palette.gold, 4, this));
            dot.setAlpha(0f);
            item.addView(dot);

            Ui.tapTarget(item);

            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { setTab(idx, true); }
            });
            nav.addView(item);
            navLabels[i] = label;
            navIcons[i] = ic;
            navDots[i] = dot;
        }
        return nav;
    }

    public void setTab(int index, boolean animate) {
        if (!stack.isEmpty()) stack.get(stack.size() - 1).onHide();
        if (index < 0 || index >= TAB_NAMES.length) index = 0;
        currentTab = index;
        Screen s;
        switch (index) {
            case 1: s = new QuranScreen(this); break;
            case 2: s = Flags.SHOW_REELS ? new ReelsScreen(this) : new StoriesScreen(this); break;
            case 3: s = new AdhkarScreen(this); break;
            case 4: s = new MoreScreen(this); break;
            case 5: s = new FastingScreen(this); break;
            default: s = new HomeScreen(this);
        }
        stack.clear();
        stack.add(s);
        show(s, animate);
        updateNav();
    }

    private long lastPushAt;

    /** Which way the incoming screen slides: +1 forward (from the right in RTL), -1 back. */
    private int pushDir;

    public void push(Screen s) { push(s, 0); }

    public void push(Screen s, int dir) {
        // A fast double tap used to push the same screen twice, so the first back
        // press looked like it did nothing.
        long now = System.currentTimeMillis();
        if (now - lastPushAt < 300) return;
        lastPushAt = now;
        if (!stack.isEmpty()) stack.get(stack.size() - 1).onHide();
        stack.add(s);
        pushDir = dir;
        try {
            show(s, true);
        } catch (Throwable t) {
            // A screen that fails to build must never take the whole app down with it.
            if (!stack.isEmpty() && stack.get(stack.size() - 1) == s) stack.remove(stack.size() - 1);
            Ui.toast(this, "حصل خطأ في فتح الشاشة، جرّب تاني");
        }
        pushDir = 0;
        updateNav();
    }

    /** Swap the top screen for another one in place: no stack growth, one animation. */
    public void replace(Screen s) { replace(s, 0); }

    public void replace(Screen s, int dir) {
        if (stack.size() > 1) popInternal();
        lastPushAt = 0;
        push(s, dir);
    }

    public void pop() {
        if (stack.size() > 1) { popInternal(); return; }
        if (currentTab != 0) { setTab(0, true); return; }
        // A pushed screen that somehow ended up as the only screen (a deep link, a cleared
        // stack) must still go back to the home tab instead of trapping the user.
        Screen root = stack.isEmpty() ? null : stack.get(0);
        if (root != null && root.tab() < 0) { setTab(0, true); return; }
        finish();
    }

    private void popInternal() {
        if (stack.size() <= 1) return;
        Screen old = stack.remove(stack.size() - 1);
        old.onHide();
        View oldView = old.view();
        if (oldView.getParent() instanceof ViewGroup) {
            ((ViewGroup) oldView.getParent()).removeView(oldView);
        }
        Screen now = stack.get(stack.size() - 1);
        View v = now.view();
        // show() detaches the covered screen when a new one is pushed, so re-attach it here.
        // Without this the host is left empty and the app shows a blank screen after back.
        v.animate().cancel();
        if (v.getParent() != host) {
            if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
            host.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            v.setAlpha(0f);
            v.setTranslationX(Ui.dpf(this, 34));
        } else {
            v.setAlpha(1f);
        }
        v.animate().alpha(1f).translationX(0f).setDuration(220).start();
        now.onShow();
        updateNav();
    }

    /** Removes a screen view that is no longer the top of the stack; safe to call twice. */
    private Runnable detach(final View gone) {
        return new Runnable() {
            @Override public void run() {
                // If the user pressed back while this fade-out was still running the view is
                // on top again: never remove it, or the host is left blank.
                if (!stack.isEmpty() && stack.get(stack.size() - 1).view() == gone) {
                    gone.setAlpha(1f);
                    gone.setClickable(true);
                    gone.setEnabled(true);
                    return;
                }
                if (gone.getParent() instanceof ViewGroup) ((ViewGroup) gone.getParent()).removeView(gone);
            }
        };
    }

    private void show(final Screen s, boolean animate) {
        View v = s.view();
        if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
        host.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final float slideIn = pushDir == 0 ? Ui.dpf(this, -34) : Ui.dpf(this, pushDir > 0 ? 72 : -72);
        if (animate) {
            v.setAlpha(0f);
            v.setTranslationX(slideIn);
            v.animate().alpha(1f).translationX(0f).setDuration(240).start();
        }
        for (int i = host.getChildCount() - 1; i >= 0; i--) {
            View child = host.getChildAt(i);
            if (child != v) {
                final View gone = child;
                // A fading screen must never eat touches while it is still attached: a
                // leftover invisible layer was leaving the app unresponsive until a gesture.
                gone.setClickable(false);
                gone.setEnabled(false);
                // A directional push carries the old screen out the other side.
                gone.animate().alpha(0f).translationX(-slideIn).setDuration(200)
                        .withEndAction(detach(gone)).start();
                host.postDelayed(detach(gone), 320);
            }
        }
        s.onShow();
    }

    private void updateNav() {
        int tab = stack.isEmpty() ? 0 : stack.get(stack.size() - 1).tab();
        boolean reels = tab == 2;
        navBar.setVisibility(reels ? View.GONE : View.VISIBLE);
        for (int k = 0; k < TAB_IDS.length; k++) {
            int i = TAB_IDS[k];
            if (navIcons[i] == null) continue;
            boolean on = i == (tab < 0 ? currentTab : tab);
            navIcons[i].setColorFilter(on ? Palette.gold : Palette.textMuted);
            navLabels[i].setTextColor(on ? Palette.gold : Palette.textMuted);
            navLabels[i].setTypeface(on ? Fonts.uiBold(this) : Fonts.ui(this));
            navDots[i].setAlpha(on ? 1f : 0f);
        }
    }

    public void refreshTheme() {
        recreate();
    }

    @Override
    public void onBackPressed() {
        if (stack.size() > 1) pop();
        else if (currentTab != 0) setTab(0, true);
        else super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!stack.isEmpty()) stack.get(stack.size() - 1).onShow();
        // Refresh every setup screen in the stack, not only the top one: the place picker
        // can sit above it, and the permissions screen must never show a stale state.
        refreshSetupScreens();
    }

    private void refreshSetupScreens() {
        for (Screen s : stack) {
            if (s instanceof SetupScreen) ((SetupScreen) s).refresh();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!stack.isEmpty()) stack.get(stack.size() - 1).onHide();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Swiping the task away destroys the activity but must not cut the recitation: the
        // media service keeps playing until the user stops it or the surah ends.
        boolean keepPlaying = App.I.audio.isPlaying() || QuranService.alive();
        if (!keepPlaying) {
            App.I.audio.release();
        } else {
            // The screen's listener is going away, not the player.
            App.I.audio.setListener(null);
        }
    }
}
