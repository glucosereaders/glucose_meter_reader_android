package whatever.glucose_bt_ble;

import android.app.Activity;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class ScanningActivity extends Activity {


    private final AtomicBoolean isScanning = new AtomicBoolean(false);
    private ScanningDeviceListAdapter adapter;
    private static final int SCAN_PERIOD = 2000;
    private final Handler handler = new Handler(Looper.getMainLooper());


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d("ScanningActivity", "onCreate called");

        setContentView(R.layout.scanning);

        setupDeviceList();

        setupScanButton();
    }

    private void setupScanButton() {
        Button scanButton = findViewById(R.id.scan_button);
        scanButton.setOnClickListener(v -> scanForDevices());
    }

    private void setupDeviceList() {
        RecyclerView recyclerView = findViewById(R.id.device_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScanningDeviceListAdapter();
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        Log.d("ScanningActivity", "onResume called");
        super.onResume();

        if (!isScanning.get()) {
            Log.d("ScanningActivity", "onResume - starting scan");
            scanForDevices();
        }
    }

    @Override
    protected void onPause() {
        Log.d("ScanningActivity", "onPause called");
        super.onPause();

        Log.d("ScanningActivity", "onPause - stopping scan");
        stopScanner();
        isScanning.set(false);

    }


    @Override
    protected void onDestroy() {
        Log.d("ScanningActivity", "onDestroy called");

        Log.d("ScanningActivity", "onDestroy - stopping scan");
        stopScanner();
        isScanning.set(false);

        super.onDestroy();
    }

    private void stopScanner() {
        Log.d("ScanningActivity", "stopScanner called");
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());
        Log.d("ScanningActivity", "isScanning: " + isScanning.get());


        try {
            if (GlucoseMeterReaderApp.getBluetoothLeScanner() != null) {
                GlucoseMeterReaderApp.getBluetoothLeScanner().stopScan(leScanCallback);
            }
        } catch (Exception e) {
            Log.e("ScanningActivity", "Error stopping scan", e);
        } finally {
            handler.removeCallbacksAndMessages(null);
            isScanning.set(false);
        }

        Log.d("ScanningActivity", "isScanning: " + isScanning.get());
    }

    private void scanForDevices() {
        Log.d("ScanningActivity", "scanForDevices called");
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());
        Log.d("ScanningActivity", "isScanning: " + isScanning.get());

        handler.post(() -> {

            TextView page_header = findViewById(R.id.scanning_header);
            page_header.setText("Scanning");

            Button scanButton = findViewById(R.id.scan_button);
            scanButton.setVisibility(View.INVISIBLE);

            RecyclerView deviceList = findViewById(R.id.device_list);
            deviceList.setVisibility(View.INVISIBLE);

            adapter.clear();

            startScanner();
        });
    }


    private final ScanCallback leScanCallback = new ScanCallback() {


        @Override
        public void onBatchScanResults(List<ScanResult> results) {
            Log.d("ScanCallback", "onBatchScanResults called");
            Log.d("ScanCallback", "isScanning: " + isScanning.get());

            super.onBatchScanResults(results);
        }

        @Override
        public void onScanFailed(int errorCode) {
            Log.e("ScanCallback", "onScanFailed called with errorCode: " + errorCode);
            Log.d("ScanCallback", "isScanning: " + isScanning.get());

            super.onScanFailed(errorCode);
        }

        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            super.onScanResult(callbackType, result);

            Log.d("ScanCallback", "onScanResult called with callbackType: " + callbackType);
            Log.d("ScanCallback", "Thread: " + Thread.currentThread().getName());
            Log.d("ScanCallback", "isScanning: " + isScanning.get());

            // TODO: clean up error handling

            if (callbackType != ScanSettings.CALLBACK_TYPE_ALL_MATCHES) {
                Log.e("ScanCallback", "unexpected callback type");
                return;
            }

            if (result == null || result.getDevice() == null) {
                Log.e("ScanCallback", "null result or null device returned");
                return;
            }

            String address = result.getDevice().getAddress();
            String name = result.getDevice().getName();


            handler.post(() -> {
                if (!adapter.hasDevice(address)) {
                    // Found new device
                    adapter.addDevice(result.getDevice(), true);
                    Log.d("ScanningActivity", "Adding device with address: " + address + " and name: " + name);
                } else {
                    // Skipping device
                    Log.d("ScanningActivity", "Skipping device with address: " + address + ", name: " + name);
                }
            });
        }
    };


    private void startScanner() {

        Log.d("ScanningActivity", "startScanner called with duration: " + ScanningActivity.SCAN_PERIOD);
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());
        Log.d("ScanningActivity", "isScanning: " + isScanning.get());

        handler.postDelayed(() -> {
            Log.d("ScanningActivity", "Stopping scanner");
            Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());
            Log.d("ScanningActivity", "isScanning: " + isScanning.get());

            if (isScanning.get()) {
                stopScanner();
            }

            TextView page_header = findViewById(R.id.scanning_header);
            page_header.setText("Devices found: " + adapter.getItemCount());

            Button scan_button = findViewById(R.id.scan_button);
            scan_button.setVisibility(View.VISIBLE);

            RecyclerView deviceList = findViewById(R.id.device_list);
            deviceList.setVisibility(View.VISIBLE);

        }, ScanningActivity.SCAN_PERIOD);


        ParcelUuid serviceUuid = ParcelUuid.fromString(GlucoseConstants.UUID_GLUCOSE_SERVICE);

        ScanFilter scanFilter = new ScanFilter.Builder()
                .setServiceUuid(serviceUuid)
                .build();

        List<ScanFilter> scanFilters = new ArrayList<>();
        scanFilters.add(scanFilter);

        ScanSettings scanSettings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();

        try {
            if (GlucoseMeterReaderApp.getBluetoothLeScanner() != null) {
                GlucoseMeterReaderApp.getBluetoothLeScanner().startScan(scanFilters, scanSettings, leScanCallback);
                isScanning.set(true);
            }
        } catch (Exception e) {
            Log.e("ScanningActivity", "Error starting scan", e);
            isScanning.set(false);
        }

    }
}



