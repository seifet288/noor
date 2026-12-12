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
    private View readingCheck;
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
    /** Magnetic declination for the user's coordinates, degrees east positive. */
    private float declination;
    /** The last few true headings, so a swinging reading can be told apart from a steady one. */
    private final float[] recent = new float[12];
    private int recentCount, recentIdx;
    private float jitter;
    private boolean trusted;

    public QiblaScreen(MainActivity a) {
        super(a);
    }

    @Override protected View onCreate() {
        double lat = prefs.cityLat(), lon = prefs.cityLon();
        qiblaBearing = Qibla.bearing(lat, lon);
        distanceKm = Qibla.distanceKm(lat, lon);
        // The phone's orientation sensor reports the magnetic azimuth; the qibla is measured from
        // true north, so the local declination has to be added or the needle is simply wrong.
        try {
            android.hardware.GeomagneticField field = new android.hardware.GeomagneticField(
                    (float) lat, (float) lon, 0f, System.currentTimeMillis());
            declination = field.getDeclination();
        } catch (Throwable ignored) {
            declination = 0f;
        }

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

        // the check is a vector icon, not a text glyph: the UI font has no check mark
        LinearLayout readingRow = Ui.row(c);
        readingRow.setGravity(Gravity.CENTER);
        readingCheck = Ui.icon(c, R.drawable.ic_check, 0xFF4CAF50, 18);
        readingCheck.setVisibility(View.GONE);
        LinearLayout.LayoutParams rcLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        rcLp.leftMargin = dp(6);
        readingRow.addView(readingCheck, rcLp);
        reading = Ui.title(c, "", 17, Palette.text);
        reading.setGravity(Gravity.CENTER);
        readingRow.addView(reading);
        root.addView(readingRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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

        LinearLayout how = Ui.col(c);
        how.setBackground(Ui.bgStroke(Palette.surfaceAlt, 18, Palette.stroke, 1, c));
        how.setPadding(dp(16), dp(12), dp(16), dp(12));
        how.addView(Ui.title(c, "إزاي تاخد أدق قراءة", 12.5f, Palette.text));
        how.addView(Ui.t(c, "١. امسك الموبايل أفقي ومتوازي مع الأرض.\n"
                + "٢. ابعد عن الحديد والموبايلات التانية والسماعات.\n"
                + "٣. لف حول نفسك ببطء لحد ما السهم الذهبي يطابق علامة الكعبة.", 11, Palette.textMuted, Fonts.ui(c)));
        LinearLayout.LayoutParams howLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        howLp.leftMargin = dp(8);
        howLp.rightMargin = dp(8);
        howLp.topMargin = dp(12);
        root.addView(how, howLp);

        // manual dial, always available, and the only option when there is no sensor
        manualCard = Ui.col(c);
        manualCard.setBackground(Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c));
        manualCard.setPadding(dp(16), dp(14), dp(16), dp(16));
        manualCard.addView(Ui.title(c, "أو دوّر بنفسك (تقدير مش دقة)", 13, Palette.text));
        manualCard.addView(Ui.t(c, "اسحب المؤشر لحد ما السهم يبص على الكعبة — ده للتقدير، للدقة استخدم البوصلة فوق.", 11, Palette.textMuted, Fonts.ui(c)));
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
                setManual(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });
        LinearLayout manualRow = Ui.row(c);
        manualRow.setPadding(0, dp(10), 0, 0);
        TextView toNorth = manualButton("اضبط على الشمال");
        toNorth.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setManual(0); }
        });
        TextView typeDeg = manualButton("اكتب الدرجة");
        typeDeg.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { askDegrees(); }
        });
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half.leftMargin = dp(4);
        manualRow.addView(toNorth, half);
        manualRow.addView(typeDeg, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        manualCard.addView(manualRow);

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
        distance.setText("القبلة " + Math.round(qiblaBearing) + "° · المسافة للكعبة " + Math.round(distanceKm) + " كم");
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

    /** The big line: how far the phone is from the qibla, in degrees and in a direction. */
    private void showAlignment() {
        if (reading == null) return;
        if (!hasHeading) {
            reading.setText("لف الموبايل لحد ما السهم يطابق الكعبة");
            return;
        }
        boolean reliable = trusted && !manualMode;
        reading.setText(Qibla.alignmentText(qiblaBearing, heading, reliable));
        double d = Math.abs(Qibla.deltaToQibla(qiblaBearing, heading));
        boolean aligned = reliable && d <= Qibla.ALIGN_TOLERANCE;
        if (readingCheck != null) {
            if (aligned && readingCheck.getVisibility() != View.VISIBLE) {
                readingCheck.setVisibility(View.VISIBLE);
                readingCheck.setAlpha(0f);
                readingCheck.setScaleX(0.6f);
                readingCheck.setScaleY(0.6f);
                readingCheck.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).start();
            } else if (!aligned && readingCheck.getVisibility() == View.VISIBLE) {
                readingCheck.animate().alpha(0f).setDuration(150).withEndAction(new Runnable() {
                    @Override public void run() { readingCheck.setVisibility(View.GONE); }
                }).start();
            }
        }
        // the check mark belongs to the sensor, the green ring belongs to the direction
        compass.setAligned(aligned);
    }

    /** Manual mode: the user turns the dial themselves, so the sensor is out of the picture. */
    private void setManual(int degrees) {
        manualMode = true;
        heading = degrees % 360;
        hasHeading = true;
        trusted = false;
        compass.setDim(false);
        compass.setHeading(heading);
        if (manual != null && manual.getProgress() != degrees) manual.setProgress(degrees);
        updateState(Qibla.WEAK, false);
        showAlignment();
    }

    /** Types a bearing instead of dragging the slider. */
    private void askDegrees() {
        final android.widget.EditText input = new android.widget.EditText(c);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setHint("مثال: ١٣٦");
        input.setGravity(Gravity.CENTER);
        input.setText(String.valueOf((int) Math.round(heading)));
        new android.app.AlertDialog.Builder(c)
                .setTitle("اكتب اتجاهك بالدرجات (٠ = الشمال)")
                .setView(input)
                .setPositiveButton("تمام", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            int deg = Integer.parseInt(input.getText().toString().trim());
                            setManual(((deg % 360) + 360) % 360);
                        } catch (Exception e) {
                            Ui.toast(c, "اكتب رقم من ٠ لـ ٣٦٠");
                        }
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private TextView manualButton(String label) {
        TextView t = Ui.t(c, label, 12, Palette.goldDeep, Fonts.uiBold(c));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(10), 0, dp(10));
        t.setBackground(Ui.ripple(c, Palette.surface, 12, Ui.alpha(Palette.gold, 0.2f)));
        Ui.tapTarget(t);
        return t;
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
            applyHeading((float) Math.toDegrees(out[0]));
        } catch (Throwable ignored) { }
    }

    private void applyHeading(float magneticAzimuth) {
        // the sensor's azimuth is from magnetic north; the qibla is from true north
        float raw = Qibla.trueHeading(magneticAzimuth, declination);
        // A jump of more than 1 degree restarts the "has it settled?" clock.
        if (Float.isNaN(lastRaw) || Math.abs(Qibla.shortestDelta(lastRaw, raw)) > 1.0f) {
            stableSince = System.currentTimeMillis();
        }
        lastRaw = raw;
        recent[recentIdx] = raw;
        recentIdx = (recentIdx + 1) % recent.length;
        if (recentCount < recent.length) recentCount++;
        jitter = Qibla.jitter(recent, recentCount);
        heading = hasHeading ? (float) Qibla.smooth(heading, raw, 0.18) : raw;
        hasHeading = true;
        compass.setHeading(heading);
        float stable = (System.currentTimeMillis() - stableSince) / 1000f;
        trusted = Qibla.trustworthy(sensorAccuracy, jitter);
        compass.setDim(!trusted);
        if (trusted && stable >= 1f) {
            updateState(Qibla.OK, true);
        } else {
            // do not present a confident angle when the reading cannot support one
            updateState(Qibla.WEAK, true);
        }
        showAlignment();
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {
        sensorAccuracy = accuracy;
    }

    private void updateState(int next, boolean animate) {
        if (next == state && animate) return;
        state = next;
        compass.setState(next);
        stateText.setText(manualMode && next == Qibla.WEAK
                ? "التدوير اليدوي — ظبّط السهم على الكعبة (تقدير)"
                : next == Qibla.OK ? Qibla.stateLabel(Qibla.OK)
                : Qibla.qualityLabel(sensorAccuracy, jitter));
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
