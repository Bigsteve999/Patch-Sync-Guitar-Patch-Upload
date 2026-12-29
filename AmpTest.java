package uk.beambank.app;
import java.io.*; import java.nio.file.*; import java.util.*;
public class AmpTest {
  static class Fake implements Amp.Link {
    byte[][] slots = new byte[5][]; Amp amp; ByteArrayOutputStream buf; List<Integer> pcs = new ArrayList<>(); int writes, max; boolean drop; int frag = 20; byte[] live;
    public void send(byte[] p) throws IOException {
      max = Math.max(max, p.length);
      if (p.length == 4 && (p[2] & 0xff) == 0xCF) { pcs.add((int) p[3]); live = slots[p[3]].clone(); return; }
      for (int i = 1; i < p.length; i++) { int x = p[i] & 0xff;
        if (x == 0xF0) buf = new ByteArrayOutputStream(); else if (x == 0xF7 && buf != null) { handle(buf.toByteArray()); buf = null; } else if (x < 128 && buf != null) buf.write(x); }
    }
    void handle(byte[] m) {
      byte[] p = Arrays.copyOfRange(m, 3, m.length);
      if ((((p[3] << 7) | p[4]) & 255) != p.length) return;
      if (p[5] == 2) { byte[] s = slots[p[6]]; byte[] r = new byte[150]; r[0] = 2; r[1] = 2; r[2] = 2; r[3] = 1; r[4] = 22; r[5] = 3; r[6] = p[6]; System.arraycopy(s, 0, r, 7, 143);
        ByteArrayOutputStream q = new ByteArrayOutputStream(); q.write(0x90); q.write(0x81); q.write(0xF0); byte[] f = new byte[153]; f[1] = 0x20; f[2] = 0x72; System.arraycopy(r, 0, f, 3, 150);
        for (byte x : f) { if (q.size() >= frag) { amp.onPacket(q.toByteArray()); q.reset(); q.write(0x90); } q.write(x); } q.write(0x81); q.write(0xF7); amp.onPacket(q.toByteArray()); }
      if (p[5] == 3) { if (p.length != 150) throw new RuntimeException("len " + p.length); writes++; if (!drop) slots[p[6]] = Arrays.copyOfRange(p, 7, 150); }
    }
  }
  static void check(boolean b, String s) { if (!b) throw new RuntimeException("FAILED: " + s); System.out.println("ok  " + s); }
  static byte[] raw(Patch p) { byte[] r = new byte[143]; System.arraycopy(p.name, 0, r, 0, 21); System.arraycopy(p.data, 0, r, 21, 122); return r; }
  public static void main(String[] a) throws Exception {
    String bak = new String(Files.readAllBytes(Paths.get(a[0]))), set = new String(Files.readAllBytes(Paths.get(a[1])));
    Patch.Bank b = Patch.parse(bak), o = Patch.parse("Here you go:\n```json\n" + set + "\n```");
    check(b.patches.size() == 5 && b.patches.get(1).title().equals("Back In Black"), "reads a real amp backup");
    for (int frag : new int[]{20, 50, 200}) {
      Fake f = new Fake(); f.frag = frag; Amp amp = new Amp(f); amp.settleMs = 1; f.amp = amp; for (int i = 0; i < 5; i++) f.slots[i] = raw(b.patches.get(i));
      List<Patch> cur = amp.readAll(s -> {}); for (int i = 0; i < 5; i++) if (!cur.get(i).same(b.patches.get(i))) throw new RuntimeException("backup differs");
      check(f.writes == 0, "backup changes nothing, reply pieces of " + frag);
      check(Amp.refuse(cur, o.patches) == null, "bank accepted"); amp.write(o.patches, s -> {});
      for (int i = 0; i < o.patches.size(); i++) if (!Arrays.equals(f.slots[i], raw(o.patches.get(i)))) throw new RuntimeException("slot " + i);
      check(Arrays.equals(f.slots[4], raw(b.patches.get(4))) && Arrays.equals(f.live, f.slots[0]) && f.max <= 20, "bank loaded, slot 5 untouched, slot 1 playing");
      amp.write(cur, s -> {}); boolean same = true; for (int i = 0; i < 5; i++) same &= Arrays.equals(f.slots[i], raw(b.patches.get(i))); check(same, "undo restores everything");
    }
    List<Patch> nam = new ArrayList<>(b.patches); byte[] nd = nam.get(1).data.clone(); nd[42] = 127; nam.set(1, new Patch(nam.get(1).name, nd));
    check(Amp.refuse(nam, o.patches).contains("Slot 2 holds a NAM"), "NAM slot refused before writing");
    Fake f = new Fake(); Amp amp = new Amp(f); amp.settleMs = 1; f.amp = amp; f.drop = true; for (int i = 0; i < 5; i++) f.slots[i] = raw(b.patches.get(i));
    try { amp.write(o.patches, s -> {}); check(false, "bad save noticed"); } catch (IOException e) { check(e.getMessage().contains("didn't save"), "bad save noticed"); }
    for (String bad : new String[]{"hello", "{\"type\":\"x\",\"patches\":[]}", set.substring(0, 200), set.replaceFirst("\"data\": ?\\[0", "\"data\":[200")}) try { Patch.parse(bad); check(false, "bad text refused"); } catch (Exception e) { check(true, "refused: " + e.getMessage()); }
    byte[] hot = o.patches.get(0).data.clone(); hot[44] = 113; check(new Patch(o.patches.get(0).name, hot).problem() != null, "gain above 10 refused");
    check(Patch.parse(o.json()).patches.get(0).same(o.patches.get(0)), "save and reopen");
    for (int t = 0; t < 8192; t++) for (byte[] p : Amp.packets(3, new byte[144], t)) if (p.length > 20) throw new RuntimeException("packet");
    check(true, "all time stamps");
  }
}
