package uk.beambank.app;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/** A short plain-text log kept on the phone, so a failed load can be explained afterwards. */
final class Trail {
  private static File file;
  private static final ArrayDeque<String> lines = new ArrayDeque<>();
  static synchronized void open(File f) {
    if (f.equals(file)) return;
    file = f; lines.clear();
    try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) { String s; while ((s = r.readLine()) != null) push(s); } catch (IOException ignored) { }
  }
  private static void push(String s) { lines.add(s); while (lines.size() > 400) lines.remove(); }
  static synchronized void add(String s) { push(new SimpleDateFormat("d MMM HH:mm:ss.SSS", Locale.UK).format(new Date()) + "  " + s.replace('\n', ' ')); }
  static synchronized void save() {
    if (file == null) return;
    try (FileOutputStream o = new FileOutputStream(file)) { o.write(all().getBytes(StandardCharsets.UTF_8)); } catch (IOException ignored) { }
  }
  static synchronized String all() { return String.join("\n", lines); }
}
