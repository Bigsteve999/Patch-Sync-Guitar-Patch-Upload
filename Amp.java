package uk.beambank.app;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** The amp's patch commands over BLE MIDI. No Android code, so it can be tested on a PC. */
final class Amp {
  interface Link { void send(byte[] packet) throws IOException; }
  interface Progress { void step(String s); }
  private static final int[] MFR = {0, 0x20, 0x72};
  private final Link link;
  private final BlockingQueue<byte[]> replies = new LinkedBlockingQueue<>();
  int settleMs = 400;
  /** True once anything has been sent that changes the amp. */
  volatile boolean wrote;
  private ByteArrayOutputStream sys;
  Amp(Link l) { link = l; }

  static List<byte[]> packets(int cmd, byte[] data, long ms) {
    int n = 6 + data.length;
    ByteArrayOutputStream body = new ByteArrayOutputStream();
    for (int x : MFR) body.write(x);
    for (int x : new int[]{2, 2, 0x7f, n >> 7, n & 0x7f, cmd}) body.write(x);
    body.write(data, 0, data.length);
    // time stamp kept below 0xC0 so it can never look like a start or stop byte
    int t = (int) (ms & 0x1fff), head = 0x80 | (t >> 7), ts = 0x80 | (t & 0x3f);
    List<byte[]> out = new ArrayList<>();
    ByteArrayOutputStream p = new ByteArrayOutputStream();
    p.write(head); p.write(ts); p.write(0xF0);
    for (byte x : body.toByteArray()) {
      if (p.size() == 20) { out.add(p.toByteArray()); p.reset(); p.write(head); }
      p.write(x);
    }
    if (p.size() > 18) { out.add(p.toByteArray()); p.reset(); p.write(head); }
    p.write(ts); p.write(0xF7); out.add(p.toByteArray());
    return out;
  }
  /** Rebuilds messages that arrive in pieces. */
  synchronized void onPacket(byte[] b) {
    for (int i = 1; i < b.length; i++) {
      int x = b[i] & 0xff, n = i + 1 < b.length ? b[i + 1] & 0xff : -1;
      if (x < 0x80) { if (sys != null && sys.size() < 512) sys.write(x); continue; }
      if (n == 0xF0) { sys = new ByteArrayOutputStream(); i++; }
      else if (n == 0xF7) { done(); i++; }
      else if (x == 0xF7) done();
      else if (n >= 0x80) sys = null;
    }
  }
  private void done() {
    if (sys == null) return;
    byte[] m = sys.toByteArray(); sys = null;
    if (m.length < 9) return;
    for (int i = 0; i < 3; i++) if (m[i] != MFR[i]) return;
    byte[] p = Arrays.copyOfRange(m, 3, m.length);
    if (p[0] == 2 && p[1] == 2 && ((p[3] << 7) | p[4]) == p.length) replies.add(p);
  }
  private void command(int cmd, byte[] data) throws IOException {
    for (byte[] p : packets(cmd, data, System.nanoTime() / 1000000)) link.send(p);
  }
  Patch read(int slot) throws Exception {
    for (int tries = 0; tries < 3; tries++) {
      if (tries > 0) Trail.add("No answer for slot " + (slot + 1) + ", asking again");
      replies.clear();
      command(2, new byte[]{(byte) slot});
      long end = System.nanoTime() + 3_000_000_000L;
      while (true) {
        byte[] p = replies.poll(Math.max(0, end - System.nanoTime()), TimeUnit.NANOSECONDS);
        if (p == null) break;
        if (p[5] == 3 && p[6] == slot && p.length == 7 + Patch.NAME + Patch.DATA) return Patch.of(Arrays.copyOfRange(p, 7, p.length));
      }
    }
    throw new IOException("The amp didn't answer for slot " + (slot + 1) + ".");
  }
  List<Patch> readAll(Progress pr) throws Exception {
    List<Patch> l = new ArrayList<>();
    for (int i = 0; i < 5; i++) { pr.step("Backing up slot " + (i + 1) + " of 5"); l.add(read(i)); }
    return l;
  }
  void select(int slot) throws Exception {
    long t = System.nanoTime() / 1000000;
    link.send(new byte[]{(byte) (0x80 | ((t & 0x1fff) >> 7)), (byte) (0x80 | (t & 0x3f)), (byte) 0xCF, (byte) slot});
    Thread.sleep(settleMs);
  }
  /** Checks everything first, so a bank is refused before anything is changed. Null entries are left alone. */
  static String refuse(List<Patch> current, List<Patch> bank) {
    for (int i = 0; i < bank.size(); i++) {
      Patch p = bank.get(i); if (p == null) continue;
      if (p.problem() != null) return "Patch " + (i + 1) + ": " + p.problem() + ".";
      if (p.isNam()) return "Patch " + (i + 1) + " uses a NAM capture, which can't be copied.";
      if (current.get(i).isNam()) return "Slot " + (i + 1) + " holds a NAM capture (" + current.get(i).title() + "). Move it to slot 5 in the Beam app first.";
    }
    return null;
  }
  void write(List<Patch> bank, Progress pr) throws Exception {
    int first = -1;
    for (int i = 0; i < bank.size(); i++) {
      Patch p = bank.get(i); if (p == null) continue;
      if (first < 0) first = i;
      pr.step("Loading " + p.title() + " into slot " + (i + 1));
      byte[] d = new byte[1 + Patch.NAME + Patch.DATA];
      d[0] = (byte) i; System.arraycopy(p.name, 0, d, 1, Patch.NAME); System.arraycopy(p.data, 0, d, 1 + Patch.NAME, Patch.DATA);
      wrote = true;
      boolean ok = false;
      for (int go = 0; go < 2 && !ok; go++) {
        if (go > 0) Trail.add("Slot " + (i + 1) + " didn't match, sending it again");
        command(3, d);
        for (int k = 0; k < 4 && !ok; k++) { Thread.sleep(settleMs); ok = read(i).same(p); }
      }
      if (!ok) throw new IOException("Slot " + (i + 1) + " didn't save properly. Use Undo to go back.");
    }
    // saving doesn't change the live sound, so make the amp load the first new patch
    if (first >= 0) { select(first == 0 ? 1 : 0); select(first); }
  }
}
