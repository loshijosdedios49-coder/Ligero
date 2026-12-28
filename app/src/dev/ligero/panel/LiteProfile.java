// SPDX-License-Identifier: GPL-3.0-or-later
package dev.ligero.panel;

import android.content.Context;

/**
 * iDroid Lite: defaults for phones with little memory (3-5 GB). When on, the app
 * <ul>
 *   <li>passes IDROID_LITE=1 to ikernel, whose jetsam then sheds earlier and keeps at most two
 *       suspended apps warm (kernel/proc.cpp, shed_levels and swap_pressure_policy);</li>
 *   <li>draws the iPhone at 2x instead of 3x unless the user chose a scale (4/9 of the pixels);</li>
 *   <li>caps the guest's refresh at 60 Hz.</li>
 * </ul>
 * The setting is "auto" by default: on under 5.5 GB of total memory.
 */
final class LiteProfile {
    static final String PREFS = "lite-profile", MODE = "mode";
    static final int AUTO = 0, ON = 1, OFF = 2;
    /** Android reports a 6 GB phone as ~5.4-5.7 GiB; a 4 GB one as ~3.5-3.8 GiB. */
    static final long AUTO_BELOW_BYTES = 5L * 1024 * 1024 * 1024 + 512L * 1024 * 1024;
    static final int LITE_SCALE = 2, LITE_MAX_HZ = 60;

    private LiteProfile() {}

    static int mode(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(MODE, AUTO);
    }

    static void setMode(Context c, int mode) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(MODE, mode).apply();
    }

    static boolean decide(int mode, long totalMem) {
        if (mode == ON) return true;
        if (mode == OFF) return false;
        return totalMem > 0 && totalMem < AUTO_BELOW_BYTES;
    }

    static boolean enabled(Context c) {
        return decide(mode(c), Setup.totalMemory(c));
    }

    /** The scale to draw at when the user has not picked one. */
    static int defaultScale(Context c) {
        return enabled(c) ? LITE_SCALE : 3;
    }

    /** Value for ikernel's IDROID_LITE: explicit either way, so the kernel never guesses. */
    static String environment(Context c) {
        return enabled(c) ? "1" : "0";
    }

    static float capRate(Context c, float rate) {
        return enabled(c) && rate > LITE_MAX_HZ ? LITE_MAX_HZ : rate;
    }

    /** The phone's languages for fwprep's -lite-languages, as "es,pt_BR,en". */
    static String languages() {
        android.os.LocaleList list = android.os.LocaleList.getDefault();
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();
        for (int i = 0; i < list.size(); i++) {
            java.util.Locale l = list.get(i);
            if (l.getLanguage().isEmpty()) continue;
            out.add(l.getLanguage());
            if (!l.getCountry().isEmpty()) out.add(l.getLanguage() + "_" + l.getCountry());
        }
        out.add("en");
        return String.join(",", out);
    }

    /**
     * MediaTek Helio G81/G85/G88 (MT6769 family: Redmi 14C, Redmi 13C, Redmi 12C...): two-core
     * Mali-G52 whose vendor Vulkan (1.1) is below the runtime floor. Ligero's Redmi 14C target.
     */
    static boolean prefersPanvkSoc() {
        String soc = android.os.Build.VERSION.SDK_INT >= 31 ? android.os.Build.SOC_MODEL : android.os.Build.HARDWARE;
        return isHelioG8x(soc);
    }

    static boolean isHelioG8x(String soc) {
        if (soc == null) return false;
        String s = soc.toUpperCase(java.util.Locale.ROOT);
        return s.startsWith("MT6769") || s.equals("MT6768");
    }
}
