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
    }

    public boolean isDarkNow() {
        return prefs.isDarkMode(this);
    }
}
