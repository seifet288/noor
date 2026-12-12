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
        maybeCheckUpdate();
        UpdateScheduler.schedule(this);
    }

    /** Runs a check now, ignoring the 24h window (used by the daily alarm). */
    public void checkForUpdateNow() {
        prefs.setUpdateCheckedAt(0L);
        maybeCheckUpdate();
    }

    private void maybeCheckUpdate() {
        long now = System.currentTimeMillis();
        if (now - prefs.updateCheckedAt() < 24L * 3600L * 1000L) return;
        UpdateChecker.check(this, new UpdateChecker.Callback() {
            @Override public void onResult(UpdateChecker.Info info, boolean newer, String error) {
                if (info == null) return;
                prefs.setUpdateCheckedAt(System.currentTimeMillis());
                prefs.setUpdateInfo(newer ? info.versionCode : 0, newer ? info.versionName : "");
            }
        });
    }

    public boolean isDarkNow() {
        return prefs.isDarkMode(this);
    }
}
