package com.noor.app;

import android.app.Application;

public class App extends Application {

    public static App I;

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
        maybeCheckUpdate();
        RemoteDataSync.refresh(this);
    }

    private void maybeCheckUpdate() {
        long now = System.currentTimeMillis();
        if (now - prefs.updateCheckedAt() < 24L * 3600L * 1000L) return;
        UpdateChecker.check(this, new UpdateChecker.Callback() {
            @Override public void onResult(UpdateChecker.Info info, boolean newer, String error) {
                if (info == null) return;
                long t = System.currentTimeMillis();
                prefs.setUpdateCheckedAt(t);
                prefs.setUpdateInfo(newer ? info.versionCode : 0, newer ? info.versionName : "");
                if (!newer) {
                    // already on the newest build: the banner and the reminder start over
                    prefs.setUpdateNotifiedCode(0);
                    prefs.setUpdateNotifiedAt(0L);
                    return;
                }
                if (UpdateLogic.shouldNotify(info.versionCode, installedVersionCode(),
                        prefs.updateNotifiedCode(), prefs.updateNotifiedAt(), t)) {
                    Notifications.showUpdate(App.this, info.versionName, info.versionCode);
                    prefs.setUpdateNotifiedCode(info.versionCode);
                    prefs.setUpdateNotifiedAt(t);
                }
            }
        });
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
