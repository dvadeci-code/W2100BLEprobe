package sk.w2100.bleprobe;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.ParcelUuid;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int REQ = 42;
    private static final UUID RYEEX_SERVICE = uuid16("B167");
    private static final UUID RYEEX_RC4 = uuid16("AA00");
    private static final UUID RYEEX_OPEN = uuid16("AA01");
    private TextView log;
    private BluetoothLeScanner scanner;
    private BluetoothGatt gatt;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24,24,24,24);
        Button start = new Button(this); start.setText("NÁJSŤ A PRIPOJIŤ W2100");
        Button clear = new Button(this); clear.setText("VYMAZAŤ LOG");
        log = new TextView(this); log.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this); sv.addView(log);
        root.addView(start); root.addView(clear); root.addView(sv, new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        start.setOnClickListener(v -> ensurePermissionsAndScan());
        clear.setOnClickListener(v -> log.setText(""));
        append("Test 0.1: iba bezpečné BLE pripojenie a čítanie notifikácií.\nHeyPlus pred testom úplne zavri.");
    }

    private void ensurePermissionsAndScan() {
        if (android.os.Build.VERSION.SDK_INT >= 31 &&
                (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED ||
                 checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT}, REQ);
            return;
        }
        scan();
    }

    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) {
        super.onRequestPermissionsResult(r,p,g);
        if (r == REQ) scan();
    }

    @SuppressWarnings("MissingPermission")
    private void scan() {
        BluetoothManager bm = getSystemService(BluetoothManager.class);
        BluetoothAdapter ba = bm.getAdapter();
        if (ba == null || !ba.isEnabled()) { append("Bluetooth nie je zapnutý."); return; }
        scanner = ba.getBluetoothLeScanner();
        append("Hľadám 'hey+ Watch'...");
        List<ScanFilter> filters = Arrays.asList(new ScanFilter.Builder().setDeviceName("hey+ Watch").build());
        ScanSettings settings = new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build();
        scanner.startScan(filters, settings, cb);
        log.postDelayed(() -> { try { scanner.stopScan(cb); } catch(Exception ignored) {} }, 15000);
    }

    private final ScanCallback cb = new ScanCallback() {
        @Override @SuppressWarnings("MissingPermission") public void onScanResult(int t, ScanResult r) {
            BluetoothDevice d = r.getDevice();
            append("Nájdené: " + d.getName() + " / " + d.getAddress());
            scanner.stopScan(this);
            gatt = d.connectGatt(MainActivity.this, false, gattCb, BluetoothDevice.TRANSPORT_LE);
        }
        @Override public void onScanFailed(int e) { append("Scan zlyhal: " + e); }
    };

    private final BluetoothGattCallback gattCb = new BluetoothGattCallback() {
        @Override @SuppressWarnings("MissingPermission") public void onConnectionStateChange(BluetoothGatt g, int status, int state) {
            append("Spojenie: status="+status+" state="+state);
            if (state == BluetoothProfile.STATE_CONNECTED) g.discoverServices();
        }
        @Override @SuppressWarnings("MissingPermission") public void onServicesDiscovered(BluetoothGatt g, int status) {
            append("Služby načítané, status="+status);
            for (BluetoothGattService s : g.getServices()) append("SERVICE " + s.getUuid());
            BluetoothGattService s = g.getService(RYEEX_SERVICE);
            if (s == null) { append("RYEEX B167 služba sa nenašla."); return; }
            append("RYEEX B167 nájdená.");
            enableNotify(g, s.getCharacteristic(RYEEX_OPEN));
            enableNotify(g, s.getCharacteristic(RYEEX_RC4));
            append("Čakám na prichádzajúce dáta. Zatiaľ nič do hodiniek neposielam.");
        }
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] value) {
            append("RX " + c.getUuid() + " : " + hex(value));
        }
        @Override @Deprecated public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            append("RX " + c.getUuid() + " : " + hex(c.getValue()));
        }
    };

    @SuppressWarnings("MissingPermission")
    private void enableNotify(BluetoothGatt g, BluetoothGattCharacteristic c) {
        if (c == null) return;
        boolean ok = g.setCharacteristicNotification(c, true);
        BluetoothGattDescriptor d = c.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"));
        if (d != null) {
            if (android.os.Build.VERSION.SDK_INT >= 33) g.writeDescriptor(d, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
            else { d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE); g.writeDescriptor(d); }
        }
        append("Notify " + c.getUuid() + " = " + ok);
    }

    private void append(String s) { runOnUiThread(() -> { log.append(s + "\n"); }); }
    private static String hex(byte[] a) { if (a==null) return "<null>"; StringBuilder b=new StringBuilder(); for(byte x:a)b.append(String.format("%02X",x)); return b.toString(); }
    private static UUID uuid16(String h) { return UUID.fromString("0000"+h.toLowerCase()+"-0000-1000-8000-00805f9b34fb"); }
}
