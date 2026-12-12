package com.noor.app;

/**
 * The qibla maths: which way the Kaaba is from a point on earth, how far it is, and how the
 * compass needle is smoothed. Pure so the tests can check it against known cities.
 */
public final class Qibla {

    public static final double KAABA_LAT = 21.4225;
    public static final double KAABA_LON = 39.8262;

    /** Compass states shown to the user. */
    public static final int CALIBRATING = 0;
    public static final int OK = 1;
    public static final int WEAK = 2;
    public static final int UNAVAILABLE = 3;

    private Qibla() { }

    /** Initial great-circle bearing to the Kaaba, degrees clockwise from north (0..360). */
    public static double bearing(double lat, double lon) {
        double la1 = Math.toRadians(lat), lo1 = Math.toRadians(lon);
        double la2 = Math.toRadians(KAABA_LAT), lo2 = Math.toRadians(KAABA_LON);
        double dLon = lo2 - lo1;
        double y = Math.sin(dLon) * Math.cos(la2);
        double x = Math.cos(la1) * Math.sin(la2) - Math.sin(la1) * Math.cos(la2) * Math.cos(dLon);
        return normalize(Math.toDegrees(Math.atan2(y, x)));
    }

    /** Great-circle distance to the Kaaba in kilometres (haversine, mean earth radius). */
    public static double distanceKm(double lat, double lon) {
        double r = 6371.0088;
        double la1 = Math.toRadians(lat), lo1 = Math.toRadians(lon);
        double la2 = Math.toRadians(KAABA_LAT), lo2 = Math.toRadians(KAABA_LON);
        double dLa = la2 - la1, dLo = lo2 - lo1;
        double a = Math.sin(dLa / 2) * Math.sin(dLa / 2)
                + Math.cos(la1) * Math.cos(la2) * Math.sin(dLo / 2) * Math.sin(dLo / 2);
        return r * 2 * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    /** Folds any angle into 0..360. */
    public static double normalize(double deg) {
        double d = deg % 360.0;
        return d < 0 ? d + 360.0 : d;
    }

    /** Signed shortest turn from one angle to another, -180..180. */
    public static double shortestDelta(double from, double to) {
        double d = normalize(to - from);
        return d > 180 ? d - 360 : d;
    }

    /**
     * Low-pass on the compass heading: move a fraction of the way along the shortest arc, so the
     * dial glides instead of jumping and a 359 -> 1 wrap does not spin the needle around.
     */
    public static double smooth(double previous, double raw, double alpha) {
        double a = Math.max(0.01, Math.min(1.0, alpha));
        return normalize(previous + shortestDelta(previous, raw) * a);
    }

    /**
     * True (geographic) heading from the sensor's magnetic azimuth and the local magnetic
     * declination, degrees east positive. Android's orientation sensor reports the magnetic
     * azimuth, so without this correction the needle is off by the declination: about +4.5 degrees
     * in Cairo, which is roughly 100 km of error at the Kaaba's distance.
     */
    public static float trueHeading(float magneticAzimuth, float declinationDeg) {
        return (float) normalize(magneticAzimuth + declinationDeg);
    }

    /** How far apart the recent raw readings are, in degrees (widest spread on the short arc). */
    public static float jitter(float[] recent, int count) {
        if (recent == null || count <= 1) return 0f;
        int n = Math.min(count, recent.length);
        float lo = 0f, hi = 0f;
        for (int i = 1; i < n; i++) {
            double d = shortestDelta(recent[0], recent[i]);
            if (d < lo) lo = (float) d;
            if (d > hi) hi = (float) d;
        }
        return hi - lo;
    }

    /**
     * Whether the reading is good enough to show as an answer. A weak sensor or a reading that keeps
     * swinging gets a warning and a calibration prompt instead of a confident number.
     */
    public static boolean trustworthy(int sensorAccuracy, float jitterDegrees) {
        if (sensorAccuracy < 0) return false;
        if (sensorAccuracy >= 3) return jitterDegrees <= 6f;
        if (sensorAccuracy == 2) return jitterDegrees <= 4f;
        return false;
    }

    public static String qualityLabel(int sensorAccuracy, float jitterDegrees) {
        if (sensorAccuracy < 0) return "الحسّاس مش متاح — استخدم التدوير اليدوي";
        if (sensorAccuracy == 0) return "البوصلة مش دقيقة دلوقتي — اعمل معايرة (شكل ٨)";
        if (!trustworthy(sensorAccuracy, jitterDegrees)) return "البوصلة مش دقيقة دلوقتي — حرّك الموبايل شوية وابعد عن الحديد";
        if (sensorAccuracy >= 3) return "الدقة عالية — السهم على القبلة";
        return "الدقة مقبولة — لو الشكل مش مظبوط اعمل معايرة";
    }

    /**
     * The state of the compass indicator.
     *
     * @param sensorAccuracy one of the SensorManager.SENSOR_STATUS_* values, or -1 when no sensor
     * @param stableSeconds  how long the heading has been steady, in seconds
     */
    public static int state(int sensorAccuracy, float stableSeconds) {
        if (sensorAccuracy < 0) return UNAVAILABLE;
        if (sensorAccuracy == 3) return OK;              // SENSOR_STATUS_ACCURACY_HIGH
        if (sensorAccuracy == 2) return stableSeconds >= 1f ? OK : WEAK;
        if (sensorAccuracy == 1) return stableSeconds >= 1f ? OK : WEAK;
        return stableSeconds >= 1.5f ? OK : CALIBRATING; // 0 = unreliable
    }

    public static String stateLabel(int state) {
        switch (state) {
            case OK: return "الدقة عالية — البوصلة مظبوطة";
            case WEAK: return "الدقة ضعيفة — قرّب الموبايل من مستوى أفقي";
            case UNAVAILABLE: return "الحسّاس مش متاح — استخدم التدوير اليدوي";
            default: return "جاري المعايرة — حرّك الموبايل على شكل ٨";
        }
    }
}
