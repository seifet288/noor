package com.noor.app;

import android.app.Application;

import java.util.concurrent.CopyOnWriteArrayList;

public class App extends Application {

    public static App I;

    /** Screens that show the update state register here so a finished check repaints them. */
    private final CopyOnWriteArrayList<Runnable> updateListeners = new CopyOnWriteArrayList<>();

    public Prefs prefs;
    public QuranRepo quran;
    public AdhkarRepo adhkar;
    public StoriesRepo stories;
    public ReelsRepo reels;
    public CitiesRepo cities;
    public QuranAudio audio;

    @Override
    public void onCreate() {
        super.onCreate();
        I = this;
        prefs = new Prefs(this);
        Palette.apply(prefs.isDarkMode(this));
        quran = new QuranRepo(this);
        adhkar = new AdhkarRepo(this);
        stories = new StoriesRepo(this);
        reels = new ReelsRepo(this);
        cities = new CitiesRepo(this);
        audio = new QuranAudio();
        Notifications.ensureChannels(this);
        RemoteData.current = RemoteData.parse(prefs.remoteData());
        maybeCheckUpdate();
        if (System.currentTimeMillis() - prefs.remoteDataAt() >= 24L * 3600L * 1000L) {
            RemoteDataSync.refresh(this);
        }
        UpdateScheduler.schedule(this);
    }

    /** Runs a check now, ignoring the 24h window (used by the daily alarm). */
    public void checkForUpdateNow() {
        prefs.setUpdateCheckedAt(0L);
        runUpdateCheck();
        RemoteDataSync.refresh(this);
    }

    /** Called whenever the app comes to the front, so the home card is never stale for long. */
    public void checkForUpdateOnOpen() {
        long now = System.currentTimeMillis();
        if (!UpdateLogic.shouldRecheck(prefs.updateCheckedAt(), now, UpdateLogic.OPEN_RECHECK_MS)) {
            notifyUpdateListeners();
            return;
        }
        runUpdateCheck();
    }

    public void addUpdateListener(Runnable r) {
        if (r != null && !updateListeners.contains(r)) updateListeners.add(r);
    }

    public void removeUpdateListener(Runnable r) {
        if (r != null) updateListeners.remove(r);
    }

    private void notifyUpdateListeners() {
        new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
            @Override public void run() {
                for (Runnable r : updateListeners) {
                    try { r.run(); } catch (Throwable ignored) { }
                }
            }
        });
    }

    private void maybeCheckUpdate() {
        long now = System.currentTimeMillis();
        if (now - prefs.updateCheckedAt() < 24L * 3600L * 1000L) return;
        runUpdateCheck();
    }

    private void runUpdateCheck() {
        UpdateChecker.check(this, new UpdateChecker.Callback() {
            @Override public void onResult(UpdateChecker.Info info, boolean newer, String error) {
                saveUpdateResult(info, newer);
            }
        });
    }

    /**
     * The one place a check result is stored, whether it came from the background check or from the
     * button on the update screen, so the home card and that screen can never disagree.
     */
    public void saveUpdateResult(UpdateChecker.Info info, boolean newer) {
        if (info == null) return;
        long t = System.currentTimeMillis();
        prefs.setUpdateCheckedAt(t);
        prefs.setUpdateInfo(UpdateLogic.savedCode(info.versionCode, installedVersionCode()),
                newer ? info.versionName : "");
        if (!newer) {
            // already on the newest build: the banner and the reminder start over
            prefs.setUpdateNotifiedCode(0);
            prefs.setUpdateNotifiedAt(0L);
            notifyUpdateListeners();
            return;
        }
        if (UpdateLogic.shouldNotify(info.versionCode, installedVersionCode(),
                prefs.updateNotifiedCode(), prefs.updateNotifiedAt(), t)) {
            Notifications.showUpdate(this, info.versionName, info.versionCode);
            prefs.setUpdateNotifiedCode(info.versionCode);
            prefs.setUpdateNotifiedAt(t);
        }
        notifyUpdateListeners();
    }

    /** The versionCode of the build that is actually installed, or 0 when it cannot be read. */
    public int installedVersionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    public boolean isDarkNow() {
        return prefs.isDarkMode(this);
    }
}
