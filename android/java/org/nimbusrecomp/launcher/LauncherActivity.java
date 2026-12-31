// SPDX-License-Identifier: GPL-3.0-only
package org.nimbusrecomp.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.text.InputFilter;
import android.text.method.DigitsKeyListener;
import android.util.Patterns;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The Nimbus Recompilation Project: Android launcher for one game or several. */
public class LauncherActivity extends Activity {
    private static final int PICK_DISC = 1, PICK_PACK = 2, PICK_TREE = 3, PICK_ROM_TREE = 4;

    private int game;                               // which of the program's games is shown
    private String[] gameIds, gameTitles, gameDols;
    private Button[] gameBtns = new Button[0];
    private TextView titleLbl;
    private FrameLayout stage;
    private String gameId;
    private String gameTitle;
    private String dolSha;
    private String eopVersion;
    private String kamiVersion;

    private SharedPreferences prefs;
    private ObservatoryViews.SkyView skyView;
    private ObservatoryViews.BannerPlinthView bannerView;
    private TextView subtitleView, descView, discStatus, coreStatus, packStatus, footerNote;
    private Button playBtn, local2Btn, lanHostBtn, lanJoinBtn, chooseDiscBtn, scanFolderBtn, packBtn;
    private final Button[] scaleBtns = new Button[4];
    private Button vsyncBtn, hudBtn;
    private EditText hostIpField;

    private boolean busy = false;
    private boolean startedGame = false;
    private int internalScale = 2;
    private boolean vsyncOn = false;
    private boolean hudOn = true;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        gameIds = getResources().getStringArray(R.array.game_ids);
        gameTitles = getResources().getStringArray(R.array.game_titles);
        gameDols = getResources().getStringArray(R.array.game_dols);
        eopVersion = getString(R.string.eop_version).trim();
        kamiVersion = getString(R.string.kami_version).trim();

        prefs = getSharedPreferences("tnrp_launcher", MODE_PRIVATE);
        bringDiscs(getSharedPreferences("launcher", MODE_PRIVATE));
        pick(Math.max(0, java.util.Arrays.asList(gameIds).indexOf(prefs.getString("game", ""))));
        readEopSettings();

        stage = new FrameLayout(this);
        skyView = new ObservatoryViews.SkyView(this, gameId);
        stage.addView(skyView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        LinearLayout columns = new LinearLayout(this);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        int pad = dp(20);
        columns.setPadding(pad, dp(16), pad, dp(16));
        columns.setGravity(Gravity.CENTER_VERTICAL);

        // ---------------- LEFT COLUMN: Observatory Hero Card (Banner + Metadata + Setup + Display)
        LinearLayout hero = glassCard();
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.32f);
        heroLp.rightMargin = dp(16);

        TextView eyebrow = label("THE NIMBUS RECOMPILATION PROJECT", 11, ObservatoryViews.GOLD, true);
        eyebrow.setLetterSpacing(0.14f);
        hero.addView(eyebrow);

        if (gameIds.length > 1) {                   // one button for each game
            LinearLayout games = row(dp(8));
            games.setPadding(0, dp(8), 0, dp(6));
            gameBtns = new Button[gameIds.length];
            String[] names = shortTitles(gameTitles);
            for (int i = 0; i < gameIds.length; ++i) {
                final int n = i;
                gameBtns[i] = pillButton(names[i], v -> showGame(n));
                games.addView(gameBtns[i], weighted());
            }
            hero.addView(games);
        }

        titleLbl = label(gameTitle, 23, ObservatoryViews.IVORY, true);
        titleLbl.setPadding(0, dp(3), 0, dp(1));
        hero.addView(titleLbl);

        subtitleView = label("", 12.5f, ObservatoryViews.SUB, false);
        hero.addView(subtitleView);

        FrameLayout bannerBox = new FrameLayout(this);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(gameIds.length > 1 ? 104 : 126));
        bLp.topMargin = dp(10);
        bLp.bottomMargin = dp(4);
        hero.addView(bannerBox, bLp);
        this.bannerBox = bannerBox;

        descView = label("Link your legally dumped GameCube ISO, GCM, or NKit disc to verify main.dol and unlock Play.",
                12f, ObservatoryViews.SUB, false);
        descView.setPadding(0, 0, 0, dp(8));
        hero.addView(descView);

        // Status rows + file pickers
        discStatus = label("", 13f, ObservatoryViews.IVORY, false);
        coreStatus = label("", 12.5f, ObservatoryViews.MINT, false);
        packStatus = label("", 12.5f, ObservatoryViews.SUB, false);
        hero.addView(discStatus);
        hero.addView(coreStatus);
        hero.addView(packStatus);

        LinearLayout fileBtns = row(dp(8));
        fileBtns.setPadding(0, dp(8), 0, dp(10));
        chooseDiscBtn = actionButton("Choose Disc…", false, v -> pickDocument(PICK_DISC));
        scanFolderBtn = actionButton("Scan Folder…", false, v -> pickDirectory(PICK_ROM_TREE));
        packBtn = actionButton("HD Textures…", false, v -> chooseTextures());
        fileBtns.addView(chooseDiscBtn, weighted());
        fileBtns.addView(scanFolderBtn, weighted());
        fileBtns.addView(packBtn, weighted());
        hero.addView(fileBtns);

        // Display & Renderer quick-sync row (writes straight to Eye of Providence settings.ini / performance.ini)
        TextView dispHdr = label("RENDERER & DISPLAY", 11f, ObservatoryViews.GOLD, true);
        dispHdr.setLetterSpacing(0.11f);
        hero.addView(dispHdr);

        LinearLayout scaleRow = row(dp(6));
        scaleRow.setPadding(0, dp(5), 0, dp(6));
        String[] sLabels = {"1x 480p", "2x 960p", "3x 1440p", "4x 1920p"};
        for (int i = 0; i < 4; ++i) {
            final int sc = i + 1;
            scaleBtns[i] = pillButton(sLabels[i], v -> {
                internalScale = sc;
                writeEopSetting("scale", sc);
                refreshUi();
            });
            scaleRow.addView(scaleBtns[i], weighted());
        }
        hero.addView(scaleRow);

        LinearLayout togRow = row(dp(8));
        vsyncBtn = pillButton("VSync: Off", v -> {
            vsyncOn = !vsyncOn;
            writeEopSetting("vsync", vsyncOn ? 1 : 0);
            refreshUi();
        });
        hudBtn = pillButton("Perf HUD: On", v -> {
            hudOn = !hudOn;
            writeHud();
            refreshUi();
        });
        togRow.addView(vsyncBtn, weighted());
        togRow.addView(hudBtn, weighted());
        hero.addView(togRow);

        columns.addView(hero, heroLp);

        // ---------------- RIGHT COLUMN: Launch & LAN Lockstep Card
        LinearLayout launchCard = glassCard();
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.92f);

        TextView launchHdr = label("LAUNCH & MULTIPLAYER", 11f, ObservatoryViews.GOLD, true);
        launchHdr.setLetterSpacing(0.12f);
        launchCard.addView(launchHdr);

        playBtn = actionButton("▶   PLAY", true, v -> startGame(false, null));
        playBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        pLp.topMargin = dp(10);
        pLp.bottomMargin = dp(8);
        launchCard.addView(playBtn, pLp);

        local2Btn = actionButton("LOCAL 2 PLAYERS", false, v -> startGame(true, null));
        LinearLayout.LayoutParams l2Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        l2Lp.bottomMargin = dp(12);
        launchCard.addView(local2Btn, l2Lp);

        TextView lanHdr = label("CROSS-PLATFORM UDP LAN LOCKSTEP", 10.5f, ObservatoryViews.GOLD, true);
        lanHdr.setLetterSpacing(0.10f);
        launchCard.addView(lanHdr);

        LinearLayout lanBtns = row(dp(8));
        lanBtns.setPadding(0, dp(6), 0, dp(8));
        lanHostBtn = actionButton("HOST ON LAN", false, v -> startGame(false, "host"));
        lanJoinBtn = actionButton("JOIN ON LAN", false, v -> startGame(false, "join"));
        lanBtns.addView(lanHostBtn, weighted());
        lanBtns.addView(lanJoinBtn, weighted());
        launchCard.addView(lanBtns);

        hostIpField = new EditText(this);
        hostIpField.setHint("Host IPv4 (blank = auto-discover)");
        hostIpField.setSingleLine(true);
        hostIpField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        hostIpField.setTextColor(ObservatoryViews.IVORY);
        hostIpField.setHintTextColor(0xFF6E7D9E);
        hostIpField.setKeyListener(DigitsKeyListener.getInstance("0123456789."));
        hostIpField.setFilters(new InputFilter[]{new InputFilter.LengthFilter(15)});
        hostIpField.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable ipBg = new GradientDrawable();
        ipBg.setColor(0xCC070B1A);
        ipBg.setCornerRadius(dp(10));
        ipBg.setStroke(dp(1), 0x55D6B262);
        hostIpField.setBackground(ipBg);
        hostIpField.setText(prefs.getString("lan_ip", ""));
        launchCard.addView(hostIpField, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        footerNote = label("Bring Your Own Disc · GPL-3.0 · Back + Start opens Eye of Providence menu.",
                11.5f, ObservatoryViews.SUB, false);
        footerNote.setPadding(0, dp(12), 0, 0);
        launchCard.addView(footerNote);

        columns.addView(launchCard, rightLp);
        scroller.addView(columns);
        stage.addView(scroller, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(stage);
        showGame(game);
    }

    private FrameLayout bannerBox;

    /** What this program says about one of its games, by its place in the lists. */
    private void pick(int n) {
        game = n;
        gameId = gameIds[n].trim();
        gameTitle = gameTitles[n].trim();
        dolSha = getResources().getStringArray(R.array.game_dols)[n].trim();
    }

    private void showGame(int n) {
        if (busy) return;
        pick(n);
        prefs.edit().putString("game", gameId).apply();
        titleLbl.setText(gameTitle);
        subtitleView.setText("Nintendo GameCube  ·  " + gameId + "  ·  Eye of Providence " + eopVersion);
        bannerView = new ObservatoryViews.BannerPlinthView(this, gameId, gameTitle);
        bannerBox.removeAllViews();
        bannerBox.addView(bannerView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        stage.removeView(skyView);
        skyView = new ObservatoryViews.SkyView(this, gameId);
        stage.addView(skyView, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        String savedUri = prefs.getString("disc." + gameId, "");
        if (!savedUri.isEmpty()) {
            verifyDiscAsync(Uri.parse(savedUri), false, null);
        } else {
            refreshUi();
        }
    }

    /** Earlier releases of these apps kept the chosen discs and texture packs in another settings file. They come along once. */
    private void bringDiscs(SharedPreferences before) {
        if (prefs.getBoolean("discs_brought", false)) return;
        SharedPreferences.Editor now = prefs.edit().putBoolean("discs_brought", true);
        for (java.util.Map.Entry<String, ?> one : before.getAll().entrySet()) {
            String key = one.getKey();
            Object value = one.getValue();
            if (prefs.contains(key)) continue;
            if (value instanceof String && (key.equals("game") || key.startsWith("disc.") || key.startsWith("pack."))) now.putString(key, (String) value);
            if (value instanceof Integer && key.startsWith("textureCount.")) now.putInt(key, (Integer) value);
        }
        now.apply();
    }

    /** What tells the games apart: of "Hero Story: Dawn" and "Hero Story: Dusk", "Dawn" and "Dusk". */
    private static String[] shortTitles(String[] all) {
        int same = all[0].length();
        for (String t : all) {
            int k = 0;
            while (k < same && k < t.length() && t.charAt(k) == all[0].charAt(k)) ++k;
            same = k;
        }
        while (same > 0 && all[0].charAt(same - 1) != ' ') --same;
        String[] out = new String[all.length];
        for (int i = 0; i < all.length; ++i) out[i] = same < all[i].length() ? all[i].substring(same) : all[i];
        return out;
    }

    @Override protected void onResume() {
        super.onResume();
        if (startedGame) {
            startedGame = false;
            footerNote.setText(readLastExitLine());
            readEopSettings();
        }
        refreshUi();
    }

    private void refreshUi() {
        boolean coreOk = Paths.core(this, gameId).isFile();
        boolean discOk = !prefs.getString("disc." + gameId, "").isEmpty()
                && gameId.equals(prefs.getString("disc_ok." + gameId, ""));
        discStatus.setText(discOk ? "✓  Disc: " + gameId + " verified & linked" : "•  Disc: Not linked yet (tap Choose Disc…)");
        discStatus.setTextColor(discOk ? ObservatoryViews.MINT : ObservatoryViews.GOLD_BRIGHT);
        coreStatus.setText(coreOk
                ? "✓  Core & Stack: lib" + gameId + ".so  ·  Kami " + kamiVersion + "  ·  EoP " + eopVersion
                : "✗  Bundled arm64 core missing");
        coreStatus.setTextColor(coreOk ? ObservatoryViews.MINT : ObservatoryViews.CORAL);

        File pack = linkedPack();
        int texCnt = prefs.getInt("textureCount." + gameId, 0);
        packStatus.setText(pack != null && texCnt > 0
                ? "✓  HD Textures: " + texCnt + " custom textures active"
                : "•  HD Textures: Original disc textures (optional pack)");
        packStatus.setTextColor(pack != null && texCnt > 0 ? ObservatoryViews.MINT : ObservatoryViews.SUB);

        for (int i = 0; i < gameBtns.length; ++i) {
            stylePill(gameBtns[i], i == game);
            gameBtns[i].setEnabled(!busy);
        }
        boolean ready = !busy && coreOk && discOk;
        playBtn.setEnabled(ready);
        playBtn.setAlpha(ready ? 1.0f : 0.45f);
        local2Btn.setEnabled(ready);
        local2Btn.setAlpha(ready ? 1.0f : 0.45f);
        lanHostBtn.setEnabled(ready);
        lanHostBtn.setAlpha(ready ? 1.0f : 0.45f);
        lanJoinBtn.setEnabled(ready);
        lanJoinBtn.setAlpha(ready ? 1.0f : 0.45f);
        chooseDiscBtn.setEnabled(!busy);
        scanFolderBtn.setEnabled(!busy);
        packBtn.setEnabled(!busy);

        for (int i = 0; i < 4; ++i) stylePill(scaleBtns[i], internalScale == i + 1);
        vsyncBtn.setText(vsyncOn ? "VSync: On" : "VSync: Off");
        stylePill(vsyncBtn, vsyncOn);
        hudBtn.setText(hudOn ? "Perf HUD: On" : "Perf HUD: Off");
        stylePill(hudBtn, hudOn);
    }

    private Uri initialPickerUri(int code) {
        String key = (code == PICK_DISC || code == PICK_ROM_TREE) ? "last_rom_uri" : "last_pack_uri";
        String saved = prefs.getString(key, "");
        if (!saved.isEmpty()) return Uri.parse(saved);
        String docId = (code == PICK_DISC || code == PICK_ROM_TREE) ? "primary:Roms/gc" : "primary:Download";
        return DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", docId);
    }

    private void pickDocument(int code) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (Build.VERSION.SDK_INT >= 26) {
            i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialPickerUri(code));
        }
        startActivityForResult(i, code);
    }

    private void pickDirectory(int code) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (Build.VERSION.SDK_INT >= 26) {
            i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialPickerUri(code));
        }
        startActivityForResult(i, code);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (req == PICK_DISC) verifyDiscAsync(uri, true, null);
        else if (req == PICK_ROM_TREE) scanRomFolderAsync(uri);
        else if (req == PICK_PACK) {
            prefs.edit().putString("last_pack_uri", uri.toString()).apply();
            importPackAsync(uri, false);
        } else if (req == PICK_TREE) {
            prefs.edit().putString("last_pack_uri", uri.toString()).apply();
            importPackAsync(uri, true);
        }
    }

    private void verifyDiscAsync(Uri uri, boolean persist, Runnable onVerified) {
        final String targetId = gameId;
        final String targetTitle = gameTitle;
        final String targetDolSha = dolSha;
        busy = true;
        footerNote.setText("Verifying GameCube disc & main.dol integrity…");
        refreshUi();
        new Thread(() -> {
            try {
                ParcelFileDescriptor fd = getContentResolver().openFileDescriptor(uri, "r");
                if (fd == null) throw new java.io.IOException("Could not open selected document");
                Disc.Info info;
                try (ParcelFileDescriptor.AutoCloseInputStream in = new ParcelFileDescriptor.AutoCloseInputStream(fd)) {
                    info = Disc.inspectAndVerify(in.getChannel(), targetId, targetTitle, targetDolSha);
                }
                if (persist) {
                    try {
                        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException se) {
                        throw new Disc.Invalid("Android refused to keep access to that file. Pick it from Internal Storage (Roms/gc or Download).");
                    }
                }
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    SharedPreferences.Editor ed = prefs.edit()
                            .putString("disc." + targetId, uri.toString())
                            .putString("disc_ok." + targetId, info.gameId);
                    if (persist) ed.putString("last_rom_uri", uri.toString());
                    ed.apply();
                    if (targetId.equals(gameId)
                            && (gameTitle.isEmpty() || gameTitle.equalsIgnoreCase(gameId))
                            && !info.internalTitle.isEmpty()) {
                        gameTitle = info.internalTitle;
                        bannerView.setGameTitle(gameTitle);
                    }
                    busy = false;
                    footerNote.setText("Disc verified: " + (info.internalTitle.isEmpty() ? targetTitle : info.internalTitle));
                    refreshUi();
                    if (onVerified != null) onVerified.run();
                });
            } catch (Exception e) {
                final String msg = e instanceof Disc.Invalid
                        ? e.getMessage()
                        : "Could not read disc image. Choose a local GameCube ISO, GCM, or NKit ISO.";
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    if (!persist) prefs.edit().remove("disc_ok." + targetId).apply();
                    busy = false;
                    footerNote.setText(msg);
                    refreshUi();
                });
            }
        }, "tnrp-verify-disc").start();
    }

    private static boolean looksLikeGcDisc(String name) {
        if (name == null) return false;
        String lo = name.toLowerCase(Locale.ROOT);
        return lo.endsWith(".iso") || lo.endsWith(".gcm") || lo.endsWith(".ciso");
    }

    private void scanRomFolderAsync(Uri treeUri) {
        busy = true;
        footerNote.setText("Scanning folder for matching GameCube discs…");
        refreshUi();
        new Thread(() -> {
            try {
                try {
                    getContentResolver().takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException se) {
                    throw new Disc.Invalid("Android refused to keep access to that folder. Choose your ROMs folder under Internal Storage.");
                }
                ContentResolver cr = getContentResolver();
                String rootId = DocumentsContract.getTreeDocumentId(treeUri);
                Uri rememberUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootId);
                List<Uri> candidates = new ArrayList<>();
                boolean[] scanFlags = new boolean[2]; // [0]=truncated, [1]=providerError
                collectDiscCandidates(cr, treeUri, rootId, candidates, new HashSet<>(), 0, scanFlags);

                String[] foundUris = new String[gameIds.length];
                String[] foundNames = new String[gameIds.length];
                int matched = 0;
                for (Uri doc : candidates) {
                    if (matched == gameIds.length) break;
                    try (ParcelFileDescriptor fd = cr.openFileDescriptor(doc, "r")) {
                        if (fd == null) continue;
                        try (ParcelFileDescriptor.AutoCloseInputStream in = new ParcelFileDescriptor.AutoCloseInputStream(fd)) {
                            String id = Disc.peekGameId(in.getChannel());
                            if (id == null) continue;
                            for (int i = 0; i < gameIds.length; ++i) {
                                String wantId = gameIds[i].trim().toUpperCase(Locale.ROOT);
                                if (foundUris[i] == null && id.equals(wantId)) {
                                    Disc.Info info = Disc.inspectAndVerify(
                                            in.getChannel(), wantId, gameTitles[i].trim(), gameDols[i].trim());
                                    foundUris[i] = doc.toString();
                                    foundNames[i] = info.internalTitle.isEmpty() ? gameTitles[i].trim() : info.internalTitle;
                                    matched++;
                                    final int doneNow = matched;
                                    runOnUiThread(() -> {
                                        if (!isDestroyed())
                                            footerNote.setText("Verified " + doneNow + " of " + gameIds.length + " discs…");
                                    });
                                    break;
                                }
                            }
                        }
                    } catch (Exception ignored) { }
                }

                final int totalMatched = matched;
                final boolean partial = (scanFlags[0] || scanFlags[1]) && matched < gameIds.length;
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    SharedPreferences.Editor ed = prefs.edit().putString("last_rom_uri", rememberUri.toString());
                    StringBuilder summary = new StringBuilder();
                    for (int i = 0; i < gameIds.length; ++i) {
                        if (foundUris[i] != null) {
                            String gid = gameIds[i].trim();
                            ed.putString("disc." + gid, foundUris[i]);
                            ed.putString("disc_ok." + gid, gid);
                            if (summary.length() > 0) summary.append(", ");
                            summary.append(foundNames[i]);
                        }
                    }
                    ed.apply();
                    busy = false;
                    String partialNote = partial ? " (partial scan: choose a narrower ROM subfolder if any disc was missed)" : "";
                    if (totalMatched > 0) {
                        footerNote.setText("Linked " + totalMatched + " of " + gameIds.length + " discs: " + summary + partialNote);
                    } else if (scanFlags[1] && candidates.isEmpty()) {
                        footerNote.setText("Could not list files in that folder. Choose your ROMs folder under Internal Storage.");
                    } else {
                        footerNote.setText("No matching verified GameCube discs found in that folder (" + candidates.size() + " checked)." + partialNote);
                    }
                    refreshUi();
                });
            } catch (Exception e) {
                final String msg = e instanceof Disc.Invalid
                        ? e.getMessage()
                        : "Could not scan that folder. Choose your ROMs folder under Internal Storage.";
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    busy = false;
                    footerNote.setText(msg);
                    refreshUi();
                });
            }
        }, "tnrp-scan-roms").start();
    }

    private static void collectDiscCandidates(ContentResolver cr, Uri tree, String dirId,
                                              List<Uri> out, Set<String> seen, int depth, boolean[] flags) {
        if (depth > 3 || out.size() >= 512) {
            flags[0] = true;
            return;
        }
        if (!seen.add(dirId)) return;
        Uri list = DocumentsContract.buildChildDocumentsUriUsingTree(tree, dirId);
        String[] cols = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE};
        try (Cursor rows = cr.query(list, cols, null, null, null)) {
            if (rows == null) {
                flags[1] = true;
                return;
            }
            while (rows.moveToNext()) {
                if (out.size() >= 512) {
                    flags[0] = true;
                    return;
                }
                String child = rows.getString(0), name = rows.getString(1), mime = rows.getString(2);
                if (child == null || name == null || name.startsWith(".")) continue;
                if (Document.MIME_TYPE_DIR.equals(mime)) {
                    if (!name.equalsIgnoreCase("Android")) {
                        collectDiscCandidates(cr, tree, child, out, seen, depth + 1, flags);
                    }
                } else if (looksLikeGcDisc(name)) {
                    out.add(DocumentsContract.buildDocumentUriUsingTree(tree, child));
                }
            }
        } catch (Exception e) {
            flags[1] = true;
        }
    }

    private File packParent() {
        return Paths.dir(new File(Paths.work(this), "textures/" + gameId));
    }

    private File linkedPack() {
        String name = prefs.getString("pack." + gameId, "");
        if (name.isEmpty()) return null;
        File f = new File(packParent(), name);
        return f.isDirectory() ? f : null;
    }

    private void chooseTextures() {
        boolean has = linkedPack() != null;
        CharSequence[] items = has
                ? new CharSequence[]{"Import HD Texture Pack (.zip)", "Import Extracted Texture Folder", "Remove Active HD Textures"}
                : new CharSequence[]{"Import HD Texture Pack (.zip)", "Import Extracted Texture Folder"};
        new AlertDialog.Builder(this)
                .setTitle("HD Texture Pack · " + gameTitle)
                .setItems(items, (d, which) -> {
                    if (which == 0) pickDocument(PICK_PACK);
                    else if (which == 1) pickDirectory(PICK_TREE);
                    else removePack();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void removePack() {
        File prev = linkedPack();
        if (prev == null) return;
        busy = true;
        footerNote.setText("Removing imported HD textures…");
        refreshUi();
        new Thread(() -> {
            prefs.edit().remove("pack." + gameId).remove("textureCount." + gameId).commit();
            TexturePack.discard(prev);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                busy = false;
                footerNote.setText("Reverted to original disc textures.");
                refreshUi();
            });
        }, "tnrp-rm-pack").start();
    }

    private void importPackAsync(Uri uri, boolean tree) {
        final File prev = linkedPack();
        busy = true;
        footerNote.setText("Validating & importing HD textures…");
        refreshUi();
        new Thread(() -> {
            String msg;
            try (TexturePack pack = new TexturePack(packParent(), gameId, PackDocuments::gameId, count ->
                    runOnUiThread(() -> {
                        if (!isDestroyed()) footerNote.setText("Importing HD textures… (" + count + " files)");
                    }))) {
                if (tree) PackDocuments.readTree(getContentResolver(), uri, pack);
                else PackDocuments.readZip(getContentResolver(), uri, pack, getCacheDir());
                File root = pack.checkedDirectory();
                prefs.edit().putString("pack." + gameId, root.getName()).putInt("textureCount." + gameId, pack.count()).commit();
                pack.keep();
                TexturePack.discard(prev);
                msg = "Imported " + pack.count() + " HD textures for " + gameTitle + ".";
            } catch (TexturePack.Invalid e) {
                msg = e.getMessage();
            } catch (Exception e) {
                msg = "Could not import texture pack. Choose a valid Android ASTC/PNG pack ZIP or folder.";
            }
            final String outMsg = msg;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                busy = false;
                footerNote.setText(outMsg);
                refreshUi();
            });
        }, "tnrp-import-pack").start();
    }

    // Eye of Providence keeps its settings in two files of its own. They hold here too: a change made in the game's menu shows
    // in this window, and a button of this window changes that line only.
    private List<String> eopLines(String name) {
        List<String> lines = new ArrayList<>();
        File ini = new File(Paths.eopUserDir(this), name);
        if (!ini.isFile()) return lines;
        try {
            for (String ln : new String(java.nio.file.Files.readAllBytes(ini.toPath()), StandardCharsets.UTF_8).split("\r?\n"))
                if (!ln.trim().isEmpty()) lines.add(ln.trim());
        } catch (Exception ignored) { }
        return lines;
    }

    private void readEopSettings() {
        boolean known = false;
        for (String ln : eopLines("settings.ini")) {
            if (ln.startsWith("scale=")) {
                known = true;
                try { internalScale = Integer.parseInt(ln.substring(6).trim()); } catch (NumberFormatException ignored) { }
            } else if (ln.startsWith("vsync=")) vsyncOn = !ln.endsWith("=0");
        }
        if (!known) writeEopSetting("scale", internalScale);
        List<String> perf = eopLines("performance.ini");
        if (perf.isEmpty()) writeHud();
        else {
            hudOn = false;
            for (String ln : perf) if (ln.endsWith("=1")) hudOn = true;
        }
    }

    private void writeEopFile(String name, List<String> lines) {
        try (OutputStream out = new FileOutputStream(new File(Paths.eopUserDir(this), name))) {
            out.write((String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) { }
    }

    private void writeEopSetting(String key, int value) {
        List<String> kept = new ArrayList<>();
        for (String ln : eopLines("settings.ini")) if (!ln.startsWith(key + "=")) kept.add(ln);
        kept.add(key + "=" + value);
        writeEopFile("settings.ini", kept);
    }

    private void writeHud() {
        List<String> rows = new ArrayList<>();
        for (String key : new String[] {"fps", "speed", "maximum", "load", "frametime", "vi", "resolution"}) rows.add(key + "=" + (hudOn ? 1 : 0));
        writeEopFile("performance.ini", rows);
    }

    private void startGame(boolean local2, String lanMode) {
        if (busy) return;
        String uriStr = prefs.getString("disc." + gameId, "");
        if (uriStr.isEmpty()) return;
        String ip = hostIpField.getText().toString().trim();
        prefs.edit().putString("lan_ip", ip).apply();
        if ("join".equals(lanMode) && !ip.isEmpty() && !Patterns.IP_ADDRESS.matcher(ip).matches()) {
            footerNote.setText("Enter a valid IPv4 host address or leave blank for auto-discovery.");
            return;
        }
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("game", gameId);
        intent.putExtra("title", gameTitle);
        intent.putExtra("rels", getResources().getStringArray(R.array.game_rels)[game]);
        intent.putExtra("idle", getResources().getStringArray(R.array.game_idles)[game]);
        intent.putExtra("fps", getResources().getIntArray(R.array.game_fps)[game]);
        intent.putExtra("disc", uriStr);
        intent.putExtra("local2", local2);
        File pack = linkedPack();
        if (pack != null) intent.putExtra("texturePack", pack.getPath());
        if (lanMode != null) {
            intent.putExtra("lan", lanMode);
            if ("join".equals(lanMode)) intent.putExtra("hostAddress", ip.isEmpty() ? "auto" : ip);
        }
        verifyDiscAsync(Uri.parse(uriStr), false, () -> {
            Paths.log(this).delete();
            startedGame = true;
            startActivity(intent);
        });
    }

    private String readLastExitLine() {
        File log = Paths.log(this);
        if (!log.isFile()) return "Session ended.";
        try (RandomAccessFile raf = new RandomAccessFile(log, "r")) {
            long sz = raf.length();
            byte[] buf = new byte[(int) Math.min(sz, 32768)];
            raf.seek(sz - buf.length);
            raf.readFully(buf);
            String[] lines = new String(buf, StandardCharsets.UTF_8).split("\r?\n");
            for (int i = lines.length - 1; i >= 0; --i) {
                String l = lines[i].trim();
                if (l.contains("lan:") || l.contains("error:") || l.contains("stopped")) return l;
            }
        } catch (Exception ignored) { }
        return "Game closed cleanly.";
    }

    // ---------------- UI factory helpers
    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private LinearLayout glassCard() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        box.setPadding(p, dp(14), p, dp(14));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xE00D142E, 0xEC080D1F});
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1.2f), 0x66D6B262);
        box.setBackground(bg);
        return box;
    }

    private LinearLayout row(int gapPx) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setDividerPadding(0);
        if (gapPx > 0) {
            GradientDrawable div = new GradientDrawable();
            div.setSize(gapPx, 1);
            r.setDividerDrawable(div);
            r.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        }
        return r;
    }

    private LinearLayout.LayoutParams weighted() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private TextView label(String txt, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(txt);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    private Button actionButton(String txt, boolean goldPrimary, View.OnClickListener cb) {
        Button b = new Button(this);
        b.setText(txt);
        b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        b.setTextColor(goldPrimary ? 0xFF0A0E1C : ObservatoryViews.IVORY);
        b.setFocusable(true);
        b.setPadding(dp(12), dp(8), dp(12), dp(8));

        GradientDrawable normal = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                goldPrimary ? new int[]{0xFFF2D68A, 0xFFD2A84E} : new int[]{0xFF17224A, 0xFF101836});
        normal.setCornerRadius(dp(11));
        normal.setStroke(dp(1.2f), goldPrimary ? 0xFFFFE7A3 : 0x66D6B262);

        GradientDrawable focused = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                goldPrimary ? new int[]{0xFFFFE7A3, 0xFFE2BA62} : new int[]{0xFF22336B, 0xFF18244F});
        focused.setCornerRadius(dp(11));
        focused.setStroke(dp(2f), ObservatoryViews.MINT);

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{android.R.attr.state_pressed}, focused);
        states.addState(new int[]{}, normal);
        b.setBackground(states);
        b.setOnClickListener(cb);
        return b;
    }

    private Button pillButton(String txt, View.OnClickListener cb) {
        Button b = new Button(this);
        b.setText(txt);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        b.setFocusable(true);
        b.setPadding(dp(8), dp(6), dp(8), dp(6));
        b.setMinimumHeight(dp(34));
        b.setMinHeight(dp(34));
        b.setOnClickListener(cb);
        stylePill(b, false);
        return b;
    }

    private void stylePill(Button b, boolean active) {
        if (b == null) return;
        b.setTextColor(active ? 0xFF071318 : ObservatoryViews.IVORY);
        b.setTypeface(Typeface.create("sans-serif", active ? Typeface.BOLD : Typeface.NORMAL));
        GradientDrawable normal = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                active ? new int[]{0xFF6AE8B4, 0xFF3AB887} : new int[]{0xFF131D3F, 0xFF0D1530});
        normal.setCornerRadius(dp(9));
        normal.setStroke(dp(1f), active ? 0xFF98F7CE : 0x449AA8C7);

        GradientDrawable focused = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                active ? new int[]{0xFF88F5C8, 0xFF4AC997} : new int[]{0xFF1E2D5E, 0xFF152046});
        focused.setCornerRadius(dp(9));
        focused.setStroke(dp(2f), ObservatoryViews.GOLD_BRIGHT);

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{android.R.attr.state_pressed}, focused);
        states.addState(new int[]{}, normal);
        b.setBackground(states);
    }
}
