package com.noor.app;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * The qibla page: a live compass that follows the phone, the bearing and the distance to the
 * Kaaba, and an honest indicator of how good the sensor reading is. If the phone has no compass
 * the page still works: it switches to a manual dial and says so.
 */
public class QiblaScreen extends Screen implements SensorEventListener {

    private CompassView compass;
    private TextView reading, distance, stateText, calibrationHint;
    private View stateDot, stateCheck;
    private SeekBar manual;
    private LinearLayout manualCard;

    private SensorManager sensors;
    private Sensor rotation;
    private Sensor accel, magnet;
    private float[] gravity, magnetic;

    private double qiblaBearing;
    private double distanceKm;
    private float heading;
    private boolean hasHeading;
    private boolean manualMode;
    private int state = Qibla.CALIBRATING;

    private float lastRaw = Float.NaN;
    private long stableSince;
    private int sensorAccuracy = -1;
    private boolean registered;

    public QiblaScreen(MainActivity a) {
        super(a);
    }

    @Override protected View onCreate() {
        double lat = prefs.cityLat(), lon = prefs.cityLon();
        qiblaBearing = Qibla.bearing(lat, lon);
        distanceKm = Qibla.distanceKm(lat, lon);

        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(14), dp(12), dp(14), dp(8));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        LinearLayout titles = Ui.col(c);
        titles.setPadding(dp(6), 0, 0, 0);
        titles.addView(Ui.title(c, "اتجاه القبلة", 18, Palette.text));
        titles.addView(Ui.t(c, prefs.cityName() + " · من موقعك الحالي", 10.5f, Palette.textMuted, Fonts.ui(c)));
        bar.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar);

        compass = new CompassView(c);
        compass.setBearing(qiblaBearing);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(256), dp(256));
        cp.gravity = Gravity.CENTER_HORIZONTAL;
        cp.topMargin = dp(6);
        root.addView(compass, cp);

        reading = Ui.title(c, "", 17, Palette.text);
        reading.setGravity(Gravity.CENTER);
        root.addView(reading, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        distance = Ui.t(c, "", 12, Palette.textMuted, Fonts.ui(c));
        distance.setGravity(Gravity.CENTER);
        root.addView(distance);

        // accuracy indicator
        LinearLayout chip = Ui.row(c);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(0, dp(12), 0, dp(4));
        stateDot = new View(c);
        stateDot.setBackground(Ui.bg(Palette.textFaint, 8, c));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(12), dp(12));
        dotLp.leftMargin = dp(8);
        chip.addView(stateDot, dotLp);
        stateText = Ui.t(c, "", 11, Palette.text, Fonts.ui(c));
        chip.addView(stateText);
        stateCheck = Ui.icon(c, R.drawable.ic_check, 0xFF4CAF50, 14);
        LinearLayout.LayoutParams chkLp = new LinearLayout.LayoutParams(dp(16), dp(16));
        chkLp.leftMargin = dp(6);
        stateCheck.setAlpha(0f);
        stateCheck.setScaleX(0.6f);
        stateCheck.setScaleY(0.6f);
        chip.addView(stateCheck, chkLp);
        root.addView(chip);

        calibrationHint = Ui.t(c, "", 10.5f, Palette.textMuted, Fonts.ui(c));
        calibrationHint.setGravity(Gravity.CENTER);
        calibrationHint.setPadding(dp(24), dp(4), dp(24), dp(10));
        root.addView(calibrationHint);

        // manual dial, always available, and the only option when there is no sensor
        manualCard = Ui.col(c);
        manualCard.setBackground(Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c));
        manualCard.setPadding(dp(16), dp(14), dp(16), dp(16));
        manualCard.addView(Ui.title(c, "أو دوّر بنفسك", 13, Palette.text));
        manualCard.addView(Ui.t(c, "اسحب المؤشر لحد ما السهم يبص على الكعبة", 11, Palette.textMuted, Fonts.ui(c)));
        manual = new SeekBar(c);
        manual.setMax(359);
        manual.setProgress((int) Math.round(qiblaBearing));
        try {
            manual.setProgressTintList(android.content.res.ColorStateList.valueOf(Palette.gold));
            manual.setThumbTintList(android.content.res.ColorStateList.valueOf(Palette.gold));
        } catch (Throwable ignored) { }
        manualCard.addView(manual);
        manual.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                manualMode = true;
                heading = progress;
                hasHeading = true;
                compass.setHeading(progress);
                reading.setText("القبلة " + Math.round(qiblaBearing) + "° — انت على " + progress + "°");
                updateState(Qibla.WEAK, false);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });
        LinearLayout.LayoutParams mcp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mcp.leftMargin = dp(8);
        mcp.rightMargin = dp(8);
        mcp.topMargin = dp(14);
        root.addView(manualCard, mcp);

        TextView foot = Ui.t(c, "الاتجاه محسوب لموقع الكعبة ٢١.٤٢٢٥، ٣٩.٨٢٦١", 10, Palette.textFaint, Fonts.ui(c));
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(16), 0, dp(10));
        root.addView(foot);

        reading.setText("القبلة " + Math.round(qiblaBearing) + "° من الشمال");
        distance.setText("المسافة للكعبة " + Math.round(distanceKm) + " كم");
        startSensors();
        root.setAlpha(0f);
        root.setTranslationY(dp(18));
        root.animate().alpha(1f).translationY(0f).setDuration(240).start();
        return root;
    }

    private void startSensors() {
        if (registered) return;
        sensors = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        if (sensors == null) { noSensor(); return; }
        rotation = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (rotation == null) {
            accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnet = sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }
        boolean ok = false;
        try {
            if (rotation != null) ok = sensors.registerListener(this, rotation, SensorManager.SENSOR_DELAY_UI);
            else if (accel != null && magnet != null) {
                boolean a = sensors.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI);
                boolean m = sensors.registerListener(this, magnet, SensorManager.SENSOR_DELAY_UI);
                ok = a && m;
            }
        } catch (Throwable ignored) { }
        registered = ok;
        if (!ok) noSensor();
    }

    private void noSensor() {
        manualMode = true;
        sensorAccuracy = -1;
        manualCard.setVisibility(View.VISIBLE);
        updateState(Qibla.UNAVAILABLE, false);
    }

    @Override public void onSensorChanged(SensorEvent e) {
        if (manualMode) return;
        try {
            float[] r = new float[9], out = new float[3];
            if (e.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                SensorManager.getRotationMatrixFromVector(r, e.values);
            } else if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                gravity = lowPass(gravity, e.values, 0.2f);
                if (magnet == null) return;
                if (!SensorManager.getRotationMatrix(r, null, gravity, magnetic)) return;
            } else if (e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
                magnetic = lowPass(magnetic, e.values, 0.2f);
                if (gravity == null) return;
                if (!SensorManager.getRotationMatrix(r, null, gravity, magnetic)) return;
            } else {
                return;
            }
            SensorManager.getOrientation(r, out);
            float raw = (float) Qibla.normalize(Math.toDegrees(out[0]));
            applyHeading(raw);
        } catch (Throwable ignored) { }
    }

    private void applyHeading(float raw) {
        // A jump of more than 1 degree restarts the "has it settled?" clock.
        if (Float.isNaN(lastRaw) || Math.abs(Qibla.shortestDelta(lastRaw, raw)) > 1.0f) {
            stableSince = System.currentTimeMillis();
        }
        lastRaw = raw;
        heading = hasHeading ? (float) Qibla.smooth(heading, raw, 0.18) : raw;
        hasHeading = true;
        compass.setHeading(heading);
        reading.setText("القبلة " + Math.round(qiblaBearing) + "° — انت على " + Math.round(heading) + "°");
        float stable = (System.currentTimeMillis() - stableSince) / 1000f;
        updateState(Qibla.state(sensorAccuracy, stable), true);
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {
        sensorAccuracy = accuracy;
    }

    private void updateState(int next, boolean animate) {
        if (next == state && animate) return;
        state = next;
        compass.setState(next);
        stateText.setText(manualMode && next == Qibla.WEAK
                ? "التدوير اليدوي — ظبّط السهم على الكعبة"
                : Qibla.stateLabel(next));
        int color = next == Qibla.OK ? 0xFF4CAF50
                : next == Qibla.WEAK ? 0xFFE0A93B
                : next == Qibla.UNAVAILABLE ? Palette.textFaint : 0xFFD9534F;
        stateDot.setBackground(Ui.bg(color, 8, c));
        calibrationHint.setText(next == Qibla.OK
                ? "تمام — سيب الموبايل أفقي ولف حواليك"
                : next == Qibla.UNAVAILABLE
                ? "الموبايل ده مفيهوش بوصلة، استخدم التدوير اليدوي تحت"
                : "حرّك الموبايل في الهوا على شكل ٨ وبعّد عن الحديد");
        if (next == Qibla.OK && animate) {
            // the moment it settles: the dot swells and the check fades in
            stateDot.setScaleX(1.6f);
            stateDot.setScaleY(1.6f);
            stateDot.animate().scaleX(1f).scaleY(1f).setDuration(260).start();
            stateCheck.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(240).start();
        } else {
            stateCheck.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(160).start();
        }
    }

    private static float[] lowPass(float[] out, float[] in, float alpha) {
        if (out == null) return in.clone();
        for (int i = 0; i < in.length && i < out.length; i++) out[i] = out[i] + alpha * (in[i] - out[i]);
        return out;
    }

    @Override public void onShow() { startSensors(); }

    @Override public void onHide() {
        try { if (sensors != null) sensors.unregisterListener(this); } catch (Throwable ignored) { }
        registered = false;
    }
}
