package uk.beambank.app;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
  static final int BG = 0xFF14181A, CARD = 0xFF1F2628, TEXT = 0xFFEEF1F1, DIM = 0xFFA9B4B6, ACC = 0xFF1EB4FF;
  private final ExecutorService work = Executors.newSingleThreadExecutor();
  private Patch.Bank bank;
  private LinearLayout card, saved;
  private TextView status;
  private Button connect, load, undo, share, downloads;
  private boolean busy;
  private Runnable afterPermission;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout root = col();
    root.setPadding(dp(20), dp(24), dp(20), dp(24));
    ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.banner); logo.setAdjustViewBounds(true); logo.setContentDescription("Patch Sync"); logo.setBackground(round(BG)); logo.setClipToOutline(true); root.addView(logo, gap(0));
    card = col(); card.setBackground(round(CARD)); card.setPadding(dp(16), dp(14), dp(16), dp(14)); root.addView(card, gap(16));
    load = button("Load onto amp", true); load.setOnClickListener(v -> confirmLoad()); root.addView(load, gap(14));
    status = text("", 15, DIM, false); status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE); root.addView(status, gap(10));
    root.addView(text("My banks", 18, TEXT, true), gap(18));
    downloads = button("Pick up new banks from Downloads", false); downloads.setOnClickListener(v -> askDownloads()); root.addView(downloads, gap(8));
    saved = col(); root.addView(saved, gap(2));
    root.addView(text("Tools", 18, TEXT, true), gap(26));
    connect = button("Check amp", false); connect.setOnClickListener(v -> run(this::check));
    undo = button("Undo last load", false); undo.setOnClickListener(v -> confirmUndo());
    LinearLayout r = new LinearLayout(this); r.addView(connect, half(0)); r.addView(undo, half(8)); root.addView(r, gap(8));
    Button open = button("Open file", false), paste = button("Paste bank", false);
    open.setOnClickListener(v -> pick()); paste.setOnClickListener(v -> paste());
    LinearLayout r2 = new LinearLayout(this); r2.addView(open, half(0)); r2.addView(paste, half(8)); root.addView(r2, gap(8));
    share = button("Back up amp and share", false); share.setOnClickListener(v -> run(this::backupAndShare)); root.addView(share, gap(8));
    ScrollView sv = new ScrollView(this); sv.setFillViewport(true); sv.setBackgroundColor(BG); sv.addView(root); setContentView(sv);
    Button log = button("Share log", false); log.setOnClickListener(v -> shareLog()); root.addView(log, gap(8));
    Trail.open(new File(getFilesDir(), "log.txt"));
    show(null); refresh();
    if (b == null) take(getIntent());
  }
  @Override protected void onResume() {
    super.onResume();
    boolean ok = false; try { ok = Environment.isExternalStorageManager(); } catch (RuntimeException ignored) { } downloads.setVisibility(ok ? View.GONE : View.VISIBLE);
    if (ok && !busy) scan(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS));
  }
  private void askDownloads() {
    new AlertDialog.Builder(this).setTitle("Pick up new banks?")
      .setMessage("Patch Sync will look in Downloads each time you open it, and add any bank files Claude has made.\n\nAndroid only offers this as access to all files. The app has no internet access, only reads small bank files in Downloads, and never changes or deletes them.")
      .setNegativeButton("Not now", null).setPositiveButton("Open settings", (d, w) -> {
        try { startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()))); }
        catch (ActivityNotFoundException e) { say("Allow all files access for Patch Sync in the phone's settings."); }
      }).show();
  }
  /** Adds bank files not seen before. Backups have no bank name, so they are skipped. */
  void scan(File dir) {
    SharedPreferences seen = getSharedPreferences("seen", MODE_PRIVATE);
    File[] fs = dir.listFiles((d, n) -> n.toLowerCase(Locale.UK).endsWith(".json"));
    if (fs == null) return;
    Arrays.sort(fs, (x, y) -> Long.compare(x.lastModified(), y.lastModified()));
    Patch.Bank last = null; int n = 0;
    for (File f : fs) {
      String key = f.getName() + "|" + f.lastModified() + "|" + f.length();
      if (f.length() > 50000 || seen.contains(key)) continue;
      try (InputStream in = new FileInputStream(f)) {
        String t = slurp(in);
        if (t.contains("\"beam-patches\"") && t.contains("\"bank\"")) { Patch.Bank k = Patch.parse(t); keep(k); last = k; n++; }
        seen.edit().putBoolean(key, true).apply();
      } catch (Exception ignored) { }
    }
    if (last != null) { show(last); refresh(); say(n == 1 ? "New bank found in Downloads." : n + " new banks found in Downloads."); }
  }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); take(i); }
  @Override protected void onDestroy() { super.onDestroy(); work.shutdown(); }

  // ---- getting a bank in
  private void take(Intent i) {
    if (i == null || i.getAction() == null) return;
    Uri u = null;
    if (Intent.ACTION_VIEW.equals(i.getAction())) u = i.getData();
    else if (Intent.ACTION_SEND.equals(i.getAction())) {
      u = i.getParcelableExtra(Intent.EXTRA_STREAM);
      if (u == null) { CharSequence t = i.getCharSequenceExtra(Intent.EXTRA_TEXT); if (t != null) accept(t.toString()); return; }
    }
    if (u != null) readUri(u);
  }
  private void readUri(Uri u) {
    try (InputStream in = getContentResolver().openInputStream(u)) { accept(slurp(in)); }
    catch (Exception e) { say("Couldn't open that file."); }
  }
  private static String slurp(InputStream in) throws IOException {
    ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
    while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.size() > 200000) throw new IOException("too big"); }
    return new String(o.toByteArray(), StandardCharsets.UTF_8);
  }
  private void accept(String t) {
    if (t.length() > 200000) { say("That's too big to be a patch bank."); return; }
    try { Patch.Bank k = Patch.parse(t); keep(k); show(k); refresh(); say("Bank ready. Nothing has been sent to the amp yet."); }
    catch (Exception e) { say(e.getMessage()); }
  }
  private void pick() {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
    try { startActivityForResult(i, 1); } catch (ActivityNotFoundException e) { say("No file picker on this phone."); }
  }
  @Override protected void onActivityResult(int q, int r, Intent d) { if (q == 1 && r == RESULT_OK && d != null && d.getData() != null) readUri(d.getData()); }
  private void paste() {
    ClipData c = getSystemService(ClipboardManager.class).getPrimaryClip();
    CharSequence t = c == null || c.getItemCount() == 0 ? null : c.getItemAt(0).coerceToText(this);
    if (t == null || t.length() == 0) say("Copy a bank first, then tap Paste bank."); else accept(t.toString());
  }

  // ---- saved banks
  private File dir() { File f = new File(getFilesDir(), "banks"); f.mkdirs(); return f; }
  /** Undo steps, oldest first. */
  private List<File> undos() {
    File[] f = getFilesDir().listFiles((d, n) -> n.startsWith("undo") && n.endsWith(".json"));
    List<File> l = f == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(f)); Collections.sort(l); return l;
  }
  private void pushUndo(Patch.Bank k) throws Exception {
    put(new File(getFilesDir(), String.format(Locale.UK, "undo%015d.json", System.currentTimeMillis())), k.json());
    List<File> l = undos(); while (l.size() > 10) l.remove(0).delete();
  }
  private void keep(Patch.Bank k) throws Exception { put(new File(dir(), Integer.toHexString(k.name.toLowerCase(Locale.UK).hashCode()) + ".json"), k.json()); }
  private static void put(File f, String s) throws IOException {
    File t = new File(f.getPath() + ".tmp");
    try (FileOutputStream o = new FileOutputStream(t)) { o.write(s.getBytes(StandardCharsets.UTF_8)); o.getFD().sync(); }
    if (!t.renameTo(f)) throw new IOException("Couldn't save on the phone.");
  }
  private static Patch.Bank get(File f) throws Exception { try (InputStream in = new FileInputStream(f)) { return Patch.parse(slurp(in)); } }
  private void refresh() {
    saved.removeAllViews();
    File[] fs = dir().listFiles((d, n) -> n.endsWith(".json"));
    if (fs == null || fs.length == 0) { saved.addView(text("Banks you add are kept here.", 15, DIM, false)); }
    else {
      Arrays.sort(fs, (x, y) -> Long.compare(y.lastModified(), x.lastModified()));
      for (File f : fs) {
        try {
          Patch.Bank k = get(f);
          LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL);
          Button b = button(k.name, false); b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL); b.setOnClickListener(v -> { if (!busy) { show(k); say(""); } });
          Button x = button("\u2715", false); x.setMinWidth(dp(48)); x.setMinimumWidth(dp(48)); x.setContentDescription("Delete " + k.name);
          x.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("Delete " + k.name + " from this phone? The amp isn't affected.").setNegativeButton("Keep", null).setPositiveButton("Delete", (d, w) -> { f.delete(); refresh(); }).show());
          LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); r.addView(b, lp);
          LinearLayout.LayoutParams xp = new LinearLayout.LayoutParams(-2, -2); xp.leftMargin = dp(8); r.addView(x, xp);
          saved.addView(r, gap(8));
        } catch (Exception ignored) { }
      }
    }
    undo.setEnabled(!busy && !undos().isEmpty());
  }
  private void show(Patch.Bank k) {
    bank = k; card.removeAllViews();
    if (k == null) { card.addView(text("No bank open", 20, TEXT, true)); card.addView(text("Ask Claude for a bank and download it, or choose one below.", 15, DIM, false), gap(4)); }
    else {
      card.addView(text(k.name, 20, TEXT, true));
      for (int i = 0; i < k.patches.size(); i++) {
        LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL);
        TextView s = text(i < 4 ? "ABCD".substring(i, i + 1) : "5", 16, BG, true); s.setGravity(Gravity.CENTER); GradientDrawable g = round(ACC); g.setCornerRadius(dp(16)); s.setBackground(g);
        r.addView(s, new LinearLayout.LayoutParams(dp(32), dp(32)));
        TextView t = text(k.patches.get(i).title(), 17, TEXT, false); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.leftMargin = dp(12); r.addView(t, p);
        card.addView(r, gap(10));
      }
    }
    load.setEnabled(k != null && !busy);
  }

  // ---- amp work
  private void confirmLoad() {
    Patch.Bank k = bank; if (k == null) return;
    int n = k.patches.size();
    String slots = n == 1 ? "slot 1" : "slots 1 to " + n;
    new AlertDialog.Builder(this).setTitle("Load " + k.name + "?")
      .setMessage("This replaces " + slots + " on the amp" + (n < 5 ? " and leaves the rest alone" : "") + ". What's there now is backed up first.\n\nClose the Beam app before you start, and turn the amp down.")
      .setNegativeButton("Cancel", null).setPositiveButton("Load", (d, w) -> run(a -> {
        List<Patch> now = a.readAll(this::post);
        String no = Amp.refuse(now, k.patches); if (no != null) throw new IOException(no);
        pushUndo(new Patch.Bank("Before " + k.name, now));
        a.write(k.patches, this::post);
        return k.name + " is on the amp. Open the Beam app again to use your pedal.";
      })).show();
  }
  private void confirmUndo() {
    new AlertDialog.Builder(this).setTitle("Undo the last load?").setMessage("This puts back the patches that were on the amp before it. Close the Beam app first.")
      .setNegativeButton("Cancel", null).setPositiveButton("Undo", (d, w) -> run(a -> {
        List<File> steps = undos(); File step = steps.get(steps.size() - 1);
        Patch.Bank old = get(step);
        List<Patch> now = a.readAll(this::post), back = new ArrayList<>();
        for (int i = 0; i < old.patches.size(); i++) { Patch p = old.patches.get(i); back.add(p.isNam() || p.same(now.get(i)) ? null : p); }
        String no = Amp.refuse(now, back); if (no != null) throw new IOException(no);
        a.write(back, this::post); step.delete();
        return "Your old patches are back.";
      })).show();
  }
  private String check(Amp a) throws Exception {
    StringBuilder s = new StringBuilder("Connected. On the amp now:");
    for (int i = 0; i < 5; i++) { Patch p = a.read(i); s.append("\n").append(i + 1).append("  ").append(p.title()).append(p.isNam() ? " (NAM capture)" : ""); }
    return s.toString();
  }
  private String backupAndShare(Amp a) throws Exception {
    List<Patch> now = a.readAll(this::post);
    String name = "Amp backup " + new SimpleDateFormat("d MMM HH.mm", Locale.UK).format(new Date());
    Patch.Bank k = new Patch.Bank(name, now); String j = k.json(); keep(k);
    runOnUiThread(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, name).putExtra(Intent.EXTRA_TEXT, j), "Share backup")));
    return "Backed up. It's in your saved banks too.";
  }
  private void shareLog() {
    String t = Trail.all(), v = "?";
    if (t.isEmpty()) { say("Nothing in the log yet."); return; }
    try { v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (PackageManager.NameNotFoundException ignored) { }
    startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "Patch Sync log")
      .putExtra(Intent.EXTRA_TEXT, "Patch Sync " + v + ", " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + "\n" + t), "Share log"));
  }
  interface Job { String go(Amp a) throws Exception; }
  private void run(Job j) {
    if (busy) return;
    if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
      afterPermission = () -> run(j);
      requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT}, 2); return;
    }
    setBusy(true); say("Looking for the amp");
    work.execute(() -> {
      String end = null; Trail.add("---- Start");
      for (int go = 0; end == null; go++) {
        Ble ble = new Ble(getApplicationContext()); Amp a = null;
        try { a = ble.connect(); end = j.go(a); Trail.add("Finished: " + end); }
        catch (Exception e) {
          String why = e.getMessage() == null ? "Something went wrong. Try again." : e.getMessage();
          Trail.add("Failed: " + why + " [" + e.getClass().getSimpleName() + "]");
          // one more go by itself, but only if it had connected and nothing on the amp has been changed
          if (go == 0 && a != null && !a.wrote && ble.dropped(e)) { post("Trying again"); SystemClock.sleep(1500); }
          else end = why;
        }
        finally { ble.close(); }
      }
      Trail.save();
      String m = end; runOnUiThread(() -> { if (isDestroyed()) return; setBusy(false); say(m); refresh(); });
    });
  }
  @Override public void onRequestPermissionsResult(int q, String[] p, int[] g) {
    boolean ok = g.length > 0; for (int x : g) ok &= x == PackageManager.PERMISSION_GRANTED;
    Runnable r = afterPermission; afterPermission = null;
    if (!ok) say("Patch Sync needs the Nearby devices permission to reach the amp. You can allow it in the phone's settings."); else if (r != null) r.run();
  }
  private void setBusy(boolean b) {
    busy = b; load.setEnabled(!b && bank != null); share.setEnabled(!b); connect.setEnabled(!b); undo.setEnabled(!b && !undos().isEmpty());
    if (b) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  }
  private void post(String s) { Trail.add(s); runOnUiThread(() -> say(s)); }
  private void say(String s) { status.setText(s); }

  // ---- small view helpers
  private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
  private LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
  private LinearLayout.LayoutParams gap(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
  private LinearLayout.LayoutParams half(int left) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.leftMargin = dp(left); return p; }
  private GradientDrawable round(int c) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(12)); return g; }
  private TextView text(String s, int sp, int c, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(c); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t; }
  private Button button(String s, boolean main) {
    Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(main ? 18 : 15); b.setMinHeight(dp(main ? 56 : 48)); b.setPadding(dp(14), dp(8), dp(14), dp(8)); b.setStateListAnimator(null);
    b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled}, {}}, new int[]{0xFF7B8688, main ? BG : TEXT}));
    StateListDrawable d = new StateListDrawable(); d.addState(new int[]{-android.R.attr.state_enabled}, round(CARD)); d.addState(new int[]{}, round(main ? ACC : 0xFF2B3437));
    b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), d, null)); return b;
  }
}
