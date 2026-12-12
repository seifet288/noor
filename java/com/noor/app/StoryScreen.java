package com.noor.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class StoryScreen extends Screen {

    private final int storyId;
    private int page = 0;
    private StoriesRepo.Story story;
    private LinearLayout bodyBox;
    private TextView pageLabel;
    private ScrollView scroller;

    public StoryScreen(MainActivity a, int storyId) {
        super(a);
        this.storyId = storyId;
    }

    @Override
    protected View onCreate() {
        story = App.I.stories.get(storyId);
        if (story == null) story = App.I.stories.stories.get(0);
        // Open where this reader left the story last time.
        int saved = prefs.storyPageOf(storyId);
        if (saved > 0 && saved < story.parts.length) page = saved;

        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(14), dp(12), dp(14), dp(8));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setPadding(dp(2), dp(2), dp(2), dp(2));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        // the story title lives on the reading page itself, not in the top bar
        View spacer = new View(c);
        bar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        final String key = "story:" + storyId;
        final android.widget.ImageView fav = Ui.iconButton(c,
                prefs.isFav(key) ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark,
                prefs.isFav(key) ? Palette.gold : Palette.textMuted);
        Ui.marginStart(fav, dp(8));
        Ui.tapTarget(fav);
        fav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.toggleFav(key);
                boolean on = prefs.isFav(key);
                fav.setImageResource(on ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark);
                fav.setColorFilter(on ? Palette.gold : Palette.textMuted);
                Ui.bounce(fav);
                Ui.toast(c, on ? "أُضيفت إلى المفضلة" : "أُزيلت من المفضلة");
            }
        });
        bar.addView(fav);
        root.addView(bar);
        root.addView(Ui.divider(c));

        scroller = new ScrollView(c);
        // white bold story text needs a dark reading surface in both themes
        scroller.setBackgroundColor(0xFF0E1A1D);
        scroller.setClipToPadding(false);
        root.addView(scroller, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        bodyBox = Ui.col(c);
        bodyBox.setBackgroundColor(0xFF0E1A1D);
        bodyBox.setPadding(dp(20), dp(18), dp(20), dp(24));
        scroller.addView(bodyBox);

        // pager bar
        LinearLayout pager = Ui.row(c);
        pager.setBackgroundColor(Palette.surface);
        pager.setPadding(dp(14), dp(10), dp(14), dp(10));
        TextView prev = Ui.title(c, "السابق", 12.5f, Palette.text);
        prev.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surfaceAlt, 14, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.15f)));
        prev.setPadding(dp(16), dp(9), dp(16), dp(9));
        Ui.tapTarget(prev);
        prev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { go(-1); }
        });
        pager.addView(prev);
        pageLabel = Ui.t(c, "", 11.5f, Palette.textMuted, Fonts.ui(c));
        pageLabel.setGravity(Gravity.CENTER);
        pager.addView(pageLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView next = Ui.title(c, "التالي", 12.5f, 0xFFFFFFFF);
        next.setBackground(Ui.ripple(c, Palette.primary, 14, Ui.alpha(0xFFFFFFFF, 0.2f)));
        next.setPadding(dp(16), dp(9), dp(16), dp(9));
        Ui.tapTarget(next);
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { go(1); }
        });
        pager.addView(next);
        root.addView(pager);

        render();
        return root;
    }

    private void render() {
        bodyBox.removeAllViews();

        // title and text on the same page: title above with clear spacing, text flows under it
        TextView head = Ui.title(c, story.title, 20f, 0xFFFFFFFF);
        head.setTypeface(Fonts.story(c));
        head.setLineSpacing(Ui.dpf(c, 4), 1.05f);
        bodyBox.addView(head);

        TextView body = Ui.t(c, story.parts[page], 17.5f, 0xFFEDF2EF, Fonts.story(c));
        body.setLineSpacing(Ui.dpf(c, 12), 1.06f);
        body.setPadding(0, dp(16), 0, 0);
        bodyBox.addView(body);

        if (pageLabel != null) pageLabel.setText((page + 1) + " من " + story.parts.length);
        if (scroller != null) scroller.post(new Runnable() {
            @Override public void run() { scroller.scrollTo(0, 0); }
        });
    }

    private void go(int delta) {
        int p = page + delta;
        if (p < 0) { Ui.toast(c, "أول صفحة"); return; }
        if (p >= story.parts.length) { Ui.toast(c, "آخر صفحة"); return; }
        page = p;
        prefs.setStoryPageOf(storyId, page);
        render();
    }

    @Override public void onHide() {
        prefs.setStoryPageOf(storyId, page);
    }
}
