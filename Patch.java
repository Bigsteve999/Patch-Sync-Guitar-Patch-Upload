package uk.beambank.app;
import java.util.*;
import org.json.*;

/** One amp patch: a 21-byte name and 122 setting bytes. */
final class Patch {
  static final int NAME = 21, DATA = 122, AMP = 42, NAM = 0x7f;
  final byte[] name, data;
  Patch(byte[] n, byte[] d) { name = n; data = d; }
  static Patch of(byte[] all) { return new Patch(Arrays.copyOfRange(all, 0, NAME), Arrays.copyOfRange(all, NAME, NAME + DATA)); }
  boolean isNam() { return data[AMP] == NAM; }
  String title() {
    StringBuilder s = new StringBuilder();
    for (byte b : name) { if (b == 0) break; if (b >= 32 && b < 127) s.append((char) b); }
    String t = s.toString().trim();
    return t.isEmpty() ? "(no name)" : t;
  }
  /** Null if safe to send, otherwise the reason it isn't. */
  String problem() {
    if (name.length != NAME || data.length != DATA) return "wrong size";
    for (byte b : name) if (b < 0) return "bad name";
    for (byte b : data) if (b < 0) return "a setting is out of range";
    if (!isNam()) for (int i = AMP + 2; i <= AMP + 8; i++) if (data[i] > 100) return "an amp knob is above 10";
    return null;
  }
  boolean same(Patch o) { return Arrays.equals(name, o.name) && Arrays.equals(data, o.data); }

  static final class Bank {
    final String name; final List<Patch> patches;
    Bank(String n, List<Patch> p) { name = n; patches = p; }
    String json() throws JSONException {
      JSONArray a = new JSONArray();
      for (Patch p : patches) a.put(new JSONObject().put("name", arr(p.name)).put("data", arr(p.data)));
      return new JSONObject().put("type", "beam-patches").put("version", 1).put("bank", name).put("patches", a).toString();
    }
  }
  private static JSONArray arr(byte[] b) { JSONArray a = new JSONArray(); for (byte x : b) a.put((int) x); return a; }
  private static byte[] bytes(JSONArray a) throws JSONException {
    byte[] b = new byte[a.length()];
    for (int i = 0; i < b.length; i++) { int v = a.getInt(i); if (v < 0 || v > 127) throw new JSONException("range"); b[i] = (byte) v; }
    return b;
  }
  static Bank parse(String text) throws Exception {
    int s = text.indexOf('{'), e = text.lastIndexOf('}');
    if (s < 0 || e < s) throw new Exception("That doesn't contain a patch bank.");
    JSONObject o; JSONArray a;
    try { o = new JSONObject(text.substring(s, e + 1)); a = o.getJSONArray("patches"); }
    catch (JSONException x) { throw new Exception("That isn't a complete patch bank."); }
    if (!"beam-patches".equals(o.optString("type"))) throw new Exception("That isn't a patch bank.");
    if (a.length() < 1 || a.length() > 5) throw new Exception("A bank needs 1 to 5 patches.");
    List<Patch> l = new ArrayList<>();
    for (int i = 0; i < a.length(); i++) {
      Patch p;
      try { JSONObject x = a.getJSONObject(i); p = new Patch(bytes(x.getJSONArray("name")), bytes(x.getJSONArray("data"))); }
      catch (JSONException x) { throw new Exception("Patch " + (i + 1) + " is damaged."); }
      String bad = p.problem(); if (bad != null) throw new Exception("Patch " + (i + 1) + ": " + bad + ".");
      l.add(p);
    }
    String n = o.optString("bank", "").trim();
    if (n.length() > 40) n = n.substring(0, 40);
    return new Bank(n.isEmpty() ? l.get(0).title() : n, l);
  }
}
