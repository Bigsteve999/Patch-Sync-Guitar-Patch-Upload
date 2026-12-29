package uk.beambank.app;
import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.Context;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.*;

/** Finds the amp and carries packets to and from it. Call from a worker thread. */
@SuppressLint("MissingPermission")
@SuppressWarnings("deprecation")
final class Ble extends BluetoothGattCallback implements Amp.Link {
  private static final UUID SVC = UUID.fromString("03b80e5a-ede8-4b33-a751-6ce34ec4c700"), CHR = UUID.fromString("7772e5db-3868-4112-a1a9-f2669d106bf3"), CFG = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
  private final Context ctx;
  private volatile Amp amp;
  private BluetoothGatt gatt;
  private BluetoothGattCharacteristic chr;
  private volatile boolean lost;
  private final BlockingQueue<int[]> events = new LinkedBlockingQueue<>();
  private static final int GONE = 0, LINK = 1, MTU = 2, SERVICES = 3, SETUP = 4, SENT = 5;
  Ble(Context c) { ctx = c; }

  Amp connect() throws Exception {
    BluetoothManager m = ctx.getSystemService(BluetoothManager.class);
    BluetoothAdapter a = m == null ? null : m.getAdapter();
    if (a == null || !a.isEnabled()) throw new IOException("Turn Bluetooth on, then try again.");
    BluetoothDevice d = known(m, a);
    Trail.add(d != null ? "Phone already knows the amp" : "Phone doesn't know the amp yet");
    Exception last = null;
    if (d != null) for (int i = 0; i < 2; i++) {
      try { return ready(d); } catch (InterruptedException e) { throw e; } catch (Exception e) { last = failed(e); }
    }
    try { d = find(a); } catch (InterruptedException e) { throw e; } catch (Exception e) { Trail.add("Search: " + e.getMessage()); throw last != null ? last : e; }
    Trail.add("Search found the amp");
    for (int i = 0; i < 3; i++) {
      try { return ready(d); } catch (InterruptedException e) { throw e; } catch (Exception e) { last = failed(e); }
    }
    throw last;
  }
  private Amp ready(BluetoothDevice d) throws Exception {
    open(d); amp = new Amp(this);
    Thread.sleep(500); // give the amp a moment before the first command
    Trail.add("Connected and ready"); return amp;
  }
  private Exception failed(Exception e) throws InterruptedException {
    Trail.add("Connection attempt failed: " + e.getMessage()); close(); Thread.sleep(1000); return e;
  }
  private static boolean isAmp(String n) { return n != null && n.toUpperCase().startsWith("BEAM MINI BLE"); }
  /** An amp the phone is already holding won't show up in a scan, so look there first. */
  private static BluetoothDevice known(BluetoothManager m, BluetoothAdapter a) {
    try {
      for (BluetoothDevice d : m.getConnectedDevices(BluetoothProfile.GATT)) if (isAmp(d.getName())) return d;
      for (BluetoothDevice d : a.getBondedDevices()) if (isAmp(d.getName())) return d;
    } catch (RuntimeException ignored) { }
    return null;
  }
  private BluetoothDevice find(BluetoothAdapter a) throws Exception {
    BluetoothLeScanner s = a.getBluetoothLeScanner();
    if (s == null) throw new IOException("Turn Bluetooth on, then try again.");
    BlockingQueue<BluetoothDevice> hit = new LinkedBlockingQueue<>();
    int[] failed = {0};
    ScanCallback cb = new ScanCallback() {
      @Override public void onScanResult(int t, ScanResult r) {
        String n = r.getScanRecord() == null ? null : r.getScanRecord().getDeviceName();
        if (n == null) n = r.getDevice().getName();
        if (isAmp(n)) hit.offer(r.getDevice());
      }
      @Override public void onScanFailed(int code) { failed[0] = code; }
    };
    s.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), cb);
    try {
      BluetoothDevice d = hit.poll(12, TimeUnit.SECONDS);
      if (d == null && failed[0] != 0) throw new IOException("The phone wouldn't search (code " + failed[0] + "). Turn Bluetooth off and on, then try again.");
      if (d == null) throw new IOException("Can't find the amp. Fully close the Beam app and any PC page. Then turn the amp off, hold its Bluetooth button while you turn it on, and try again.");
      return d;
    } finally { try { s.stopScan(cb); } catch (RuntimeException ignored) { } }
  }
  private void open(BluetoothDevice d) throws Exception {
    lost = false; events.clear();
    gatt = d.connectGatt(ctx, false, this, BluetoothDevice.TRANSPORT_LE);
    await(LINK, "connect", 12); Trail.add("Link up");
    if (gatt.requestMtu(247)) { int[] m = next(MTU, 5); Trail.add("Packet size " + (m == null ? "no answer" : "code " + m[1])); }
    if (!gatt.discoverServices()) throw new IOException("Couldn't talk to the amp. Try again.");
    await(SERVICES, "read", 10); Trail.add("Services read");
    BluetoothGattService s = gatt.getService(SVC);
    chr = s == null ? null : s.getCharacteristic(CHR);
    BluetoothGattDescriptor c = chr == null ? null : chr.getDescriptor(CFG);
    if (c == null) throw new IOException("The amp's control connection isn't there. Turn the amp off and on, then try again.");
    gatt.setCharacteristicNotification(chr, true);
    c.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
    if (!gatt.writeDescriptor(c)) throw new IOException("Couldn't talk to the amp. Try again.");
    await(SETUP, "set up", 15);
    chr.setWriteType((chr.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0 ? BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE : BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
  }
  /** Waits for one kind of answer. Late answers to earlier steps are skipped, not mistaken for this one. */
  private int[] next(int kind, int secs) throws InterruptedException {
    long end = System.nanoTime() + secs * 1_000_000_000L;
    while (true) {
      int[] e = events.poll(Math.max(0, end - System.nanoTime()), TimeUnit.NANOSECONDS);
      if (e == null || e[0] == kind || e[0] == GONE) return e;
    }
  }
  private void await(int kind, String what, int secs) throws Exception {
    int[] e = next(kind, secs);
    Integer st = e == null ? null : (Integer) e[1];
    if (lost) throw new IOException("The amp dropped the connection (code " + st + ").");
    if (st == null || st != 0) throw new IOException("Couldn't " + what + " (" + (st == null ? "no answer" : "code " + st) + "). Try again.");
  }
  @Override public void send(byte[] p) throws IOException {
    if (lost || gatt == null) throw new IOException("The amp dropped the connection.");
    events.clear();
    chr.setValue(p);
    try {
      boolean ok = false;
      for (int i = 0; i < 10 && !(ok = gatt.writeCharacteristic(chr)); i++) Thread.sleep(20);
      if (!ok) throw new IOException("Couldn't send to the amp.");
      await(SENT, "send", 5);
      Thread.sleep(5);
    } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException("Stopped."); }
  }
  /** True for a link problem, as opposed to a bank being refused. */
  boolean dropped(Exception e) { String m = String.valueOf(e.getMessage()); return lost || m.startsWith("The amp") || m.startsWith("Couldn't send"); }
  void close() { if (gatt != null) { try { gatt.disconnect(); gatt.close(); } catch (RuntimeException ignored) { } gatt = null; } amp = null; }

  @Override public void onConnectionStateChange(BluetoothGatt g, int st, int now) {
    if (now == BluetoothProfile.STATE_CONNECTED) { if (g == gatt || gatt == null) events.offer(new int[]{LINK, st}); }
    else if (now == BluetoothProfile.STATE_DISCONNECTED) { Trail.add("Disconnected, code " + st); if (g == gatt || gatt == null) { lost = true; events.offer(new int[]{GONE, st}); } }
  }
  @Override public void onMtuChanged(BluetoothGatt g, int mtu, int st) { events.offer(new int[]{MTU, st}); }
  @Override public void onServicesDiscovered(BluetoothGatt g, int st) { events.offer(new int[]{SERVICES, st}); }
  @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int st) { events.offer(new int[]{SETUP, st}); }
  @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int st) { events.offer(new int[]{SENT, st}); }
  @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) { got(c.getValue()); }
  @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] v) { got(v); }
  private void got(byte[] v) { Amp a = amp; if (a != null && v != null) a.onPacket(v.clone()); }
}
