package com.noor.app;

import android.content.Context;
import android.view.View;

public abstract class Screen {

    protected final MainActivity act;
    protected final Context c;
    protected final Prefs prefs;
    private View view;

    public Screen(MainActivity a) {
        this.act = a;
        this.c = a;
        this.prefs = App.I.prefs;
    }

    protected abstract View onCreate();

    public final View view() {
        if (view == null) view = onCreate();
        return view;
    }

    public void onShow() {}

    public void onHide() {}

    /** bottom navigation index this screen belongs to, or -1 */
    public int tab() { return -1; }

    protected int W() { return android.view.ViewGroup.LayoutParams.MATCH_PARENT; }
    protected int dp(float v) { return Ui.dp(c, v); }
}
