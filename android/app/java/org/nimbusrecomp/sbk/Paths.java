// SPDX-License-Identifier: GPL-3.0-only
package org.nimbusrecomp.sbk;

import android.content.Context;

import java.io.File;

/** The app's work folder, laid out as ../work is on the desktop: <id>/core, saves/<id>, eop, logs. */
final class Paths {
    private Paths() { }

    static File work(Context c) { return dir(new File(c.getFilesDir(), "work")); }
    static File core(Context c, String game) { return new File(dir(new File(work(c), game + "/core")), game + ".so"); }
    static File saves(Context c, String game) { return dir(new File(work(c), "saves/" + game)); }
    static File log(Context c) { return new File(dir(new File(work(c), "logs")), "last-run.log"); }

    static File dir(File f) { f.mkdirs(); return f; }
}
