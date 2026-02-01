package whatever.glucose_bt_ble;

import android.app.Activity;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Intent;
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
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;

public class ScanningActivity extends Activity {


    private final ConcurrentLinkedDeque<Runnable> commandQueue = new ConcurrentLinkedDeque<>();
    private final AtomicBoolean isCommandBusy = new AtomicBoolean(false);
    private DeviceListAdapter adapter;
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
        scanButton.setOnClickListener(v -> {
            scanForDevices();
        });
    }

    private void setupDeviceList() {
        RecyclerView recyclerView = findViewById(R.id.device_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DeviceListAdapter();
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();

        Log.d("ScanningActivity", "onResume called");

        scanForDevices();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacksAndMessages(null);

        try {
            if (GlucoseMeterReaderApp.getBluetoothLeScanner() != null) {
                GlucoseMeterReaderApp.getBluetoothLeScanner().stopScan(leScanCallback);
            }
        } catch (Exception e) {
            Log.e("ScanningActivity", "Error stopping scan", e);
        }
        isCommandBusy.set(false);
        commandQueue.clear();
    }

    @Override
    protected void onDestroy() {
        Log.d("ScanningActivity", "onDestroy called");
        handler.removeCallbacksAndMessages(null);
        commandQueue.clear();
        isCommandBusy.set(false);

        try {
            if (GlucoseMeterReaderApp.getBluetoothLeScanner() != null) {
                GlucoseMeterReaderApp.getBluetoothLeScanner().stopScan(leScanCallback);
            }
        } catch (Exception e) {
            Log.e("ScanningActivity", "Error stopping scan", e);
        }

        super.onDestroy();
    }

    private void scanForDevices() {
        Log.d("ScanningActivity", "findUnbondedDevices called");
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());
        handler.post(() -> {
            TextView page_header = findViewById(R.id.scanning_header);
            page_header.setText("Scanning");

            Button scanButton = findViewById(R.id.scan_button);
            scanButton.setVisibility(View.INVISIBLE);

            RecyclerView deviceList = findViewById(R.id.device_list);
            deviceList.setVisibility(View.INVISIBLE);

            adapter.clear();
            enqueueCommand(new FindDevicesRunnable());
        });
    }


    private void enqueueCommand(Runnable command) {
        Log.d("ScanningActivity", "enqueueCommand: runnable = " + command.getClass());
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());
        Log.d("ScanningActivity", "isCommandBusy: " + isCommandBusy);

        Log.d("ScanningActivity", "queue size before: " + commandQueue.size());
        commandQueue.addLast(command);
        Log.d("ScanningActivity", "queue size after: " + commandQueue.size());
        if (!isCommandBusy.get()) {
            handler.post(this::nextCommand);
        }
    }

    private void nextCommand() {
        Log.d("ScanningActivity", "nextCommand");
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());
        Log.d("ScanningActivity", "isCommandBusy: " + isCommandBusy);
        if (isCommandBusy.get()) return;

        Log.d("ScanningActivity", "queue size before: " + commandQueue.size());
        Runnable command = commandQueue.poll();
        Log.d("ScanningActivity", "queue size after: " + commandQueue.size());
        if (command != null) {
            handler.post(() -> {
                isCommandBusy.set(true);
                command.run();
            });
        }
    }

    private final ScanCallback leScanCallback = new ScanCallback() {


        @Override
        public void onBatchScanResults(List<ScanResult> results) {
            super.onBatchScanResults(results);
            Log.d("ScanCallback", "onBatchScanResults called");
        }

        @Override
        public void onScanFailed(int errorCode) {
            super.onScanFailed(errorCode);
            Log.d("ScanCallback", "onScanResult called with errorCode: " + errorCode);
        }

        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            super.onScanResult(callbackType, result);

            Log.d("ScanCallback", "onScanResult called with callbackType: " + callbackType);
            Log.d("ScanCallback", "Thread: " + Thread.currentThread().getName());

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


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Log.d("ScanningActivity", "onActivityResult called");
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());

    }


    private class FindDevicesRunnable implements Runnable {

        @Override
        public void run() {

            Log.d("FindDevicesRunnable", "run called with duration: " + ScanningActivity.SCAN_PERIOD);
            Log.d("FindDevicesRunnable", "Thread: " + Thread.currentThread().getName());

            handler.postDelayed(() -> {
                Log.d("FindDevicesRunnable", "Stopping scanner");
                Log.d("FindDevicesRunnable", "Thread: " + Thread.currentThread().getName());

                GlucoseMeterReaderApp.getBluetoothLeScanner().stopScan(leScanCallback);

                TextView page_header = findViewById(R.id.scanning_header);
                page_header.setText("Devices found: " + adapter.getItemCount());

                Button scan_button = findViewById(R.id.scan_button);
                scan_button.setVisibility(View.VISIBLE);

                RecyclerView deviceList = findViewById(R.id.device_list);
                deviceList.setVisibility(View.VISIBLE);

                isCommandBusy.set(false);
                nextCommand();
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
                GlucoseMeterReaderApp.getBluetoothLeScanner().startScan(scanFilters, scanSettings, leScanCallback);
            } catch (Exception e) {
                Log.e("ScanningActivity", "Error starting scan", e);
                isCommandBusy.set(false);
                nextCommand();
            }

        }
    }


}
