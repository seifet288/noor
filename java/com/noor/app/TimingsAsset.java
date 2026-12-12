package com.noor.app;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** Reads the bundled timing table out of the app's assets. */
public final class TimingsAsset {

    private TimingsAsset() { }

    public static String read(android.content.Context c) {
        try {
            InputStream in = c.getAssets().open(AudioTimings.ASSET);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return null;
        }
    }
}
