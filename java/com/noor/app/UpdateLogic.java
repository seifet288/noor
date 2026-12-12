package com.noor.app;

/**
 * The decisions behind the in-app updater: is a published build newer than the installed one, is it
 * time to remind the user again, and how far along is the download. Pure Java so it can be tested
 * without a device.
 */
public final class UpdateLogic {

    /** How long to wait before repeating the "update available" notification. */
    public static final long NOTIFY_WINDOW_MS = 24L * 3600L * 1000L;

    private UpdateLogic() { }

    /** A published build is an update only when its versionCode is higher than the installed one. */
    public static boolean isNewer(int remoteCode, int installedCode) {
        return remoteCode > 0 && remoteCode > installedCode;
    }

    /**
     * Whether to post the update notification now. A build we have never notified about goes out at
     * once; the same build is repeated once per window until the user updates.
     */
    public static boolean shouldNotify(int remoteCode, int installedCode, int notifiedCode,
                                       long notifiedAt, long now) {
        if (!isNewer(remoteCode, installedCode)) return false;
        if (notifiedCode != remoteCode) return true;
        if (notifiedAt <= 0L) return true;
        return now - notifiedAt >= NOTIFY_WINDOW_MS;
    }

    /** Re-check this often while the app is in use, so a release shows up within minutes. */
    public static final long OPEN_RECHECK_MS = 5L * 60L * 1000L;

    /** Whether enough time has passed to run another check. */
    public static boolean shouldRecheck(long lastCheckedAt, long now, long minIntervalMs) {
        if (lastCheckedAt <= 0L) return true;
        return now - lastCheckedAt >= minIntervalMs;
    }

    /** What to store as the pending update code: the published build when it is newer, else 0. */
    public static int savedCode(int remoteCode, int installedCode) {
        return isNewer(remoteCode, installedCode) ? remoteCode : 0;
    }

    /** Whether the home screen shows the "update available" card. */
    public static boolean bannerVisible(int publishedCode, int installedCode) {
        return isNewer(publishedCode, installedCode);
    }

    /** Download progress in whole percent, or -1 when the server did not send a length. */
    public static int percent(long done, long total) {
        if (total <= 0L) return -1;
        if (done <= 0L) return 0;
        long p = done * 100L / total;
        if (p > 100L) p = 100L;
        return (int) p;
    }

    /** The file is only good once we have every byte the server promised. */
    public static boolean complete(long done, long total) {
        return total <= 0L ? done > 0L : done >= total;
    }

    /** "1.51" style label, and a size in megabytes for the screen. */
    public static String megabytes(long bytes) {
        if (bytes <= 0L) return "";
        long mb = Math.round(bytes / (1024.0 * 1024.0));
        return mb + " ميجا";
    }
}
