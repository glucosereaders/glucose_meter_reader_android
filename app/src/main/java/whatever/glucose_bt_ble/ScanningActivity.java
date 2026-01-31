package whatever.glucose_bt_ble;

import static android.bluetooth.BluetoothDevice.BOND_BONDED;
import static android.bluetooth.BluetoothDevice.BOND_BONDING;
import static android.bluetooth.BluetoothDevice.BOND_NONE;
import static android.bluetooth.BluetoothDevice.DEVICE_TYPE_CLASSIC;
import static android.bluetooth.BluetoothDevice.DEVICE_TYPE_DUAL;
import static android.bluetooth.BluetoothDevice.DEVICE_TYPE_LE;
import static android.bluetooth.BluetoothDevice.DEVICE_TYPE_UNKNOWN;

import android.app.Activity;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.Log;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;

public class ScanningActivity extends Activity  {


    private final ConcurrentLinkedDeque<Runnable> commandQueue = new ConcurrentLinkedDeque<>();
    private final AtomicBoolean isCommandBusy = new AtomicBoolean(false);

    private DeviceListAdapter adapter;
    private final List<BluetoothDevice> deviceList = Collections.synchronizedList(new ArrayList<>());

    private static final int SCAN_PERIOD = 1000;

    private final HashMap<String, BluetoothDevice> devices = new HashMap<>();

    private final Handler handler = new Handler(Looper.getMainLooper());


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d("ScanningActivity", "onCreate called");

        setContentView(R.layout.scanning);

        initDeviceList();
    }

    private void initDeviceList() {
        RecyclerView recyclerView = findViewById(R.id.device_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DeviceListAdapter(deviceList);
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();

        Log.d("ScanningActivity", "onResume called");

        scanForDevices();
    }




    private void scanForDevices() {
        Log.d("ScanningActivity", "findUnbondedDevices called");
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());
        handler.post(() -> {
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
        public void onScanResult(int callbackType, ScanResult result) {
            super.onScanResult(callbackType, result);

            Log.d("ScanCallback", "onScanResult called with callbackType: " + callbackType);
            Log.d("ScanCallback", "Thread: " + Thread.currentThread().getName());

            if (callbackType != ScanSettings.CALLBACK_TYPE_ALL_MATCHES) {
                Log.e("ScanCallback", "unexpected callback type");
                finish();
                return;
            }

            if (result == null || result.getDevice() == null) {
                Log.e("ScanCallback", "null result or null device returned");
                finish();
                return;
            }

            String address = result.getDevice().getAddress();
            String name = result.getDevice().getName();

            if (!devices.containsKey(address)) {

                ScanRecord scanRecord = result.getScanRecord();
                if (scanRecord == null) {
                    Log.e("ScanningActivity", "No scan record - skipping device with address: " + address);
                    finish();
                    return;
                }

                List<ParcelUuid> serviceUuids = scanRecord.getServiceUuids();
                boolean foundGlucoseService = false;
                if (serviceUuids != null && !serviceUuids.isEmpty()) {
                    for (ParcelUuid uuid : serviceUuids) {
                        UUID glucoseServiceUuid = UUID.fromString(GlucoseConstants.UUID_GLUCOSE_SERVICE);
                        if (uuid.getUuid().equals(glucoseServiceUuid)) {
                            foundGlucoseService = true;
                        }
                    }
                }
                if (!foundGlucoseService) {
                    Log.d("ScanningActivity", "No glucose service - skipping device with address: " + address);
                    return;
                } else {
                    Log.d("ScanningActivity", "Found glucose service for device with address: " + address);
                }

                int appearance = getAppearance(scanRecord);
                Log.d("ScanningActivity", "Appearance: " + appearance);

                checkDevice(result.getDevice());

                // Found new device
                if (result.getDevice().getType() != DEVICE_TYPE_UNKNOWN) {
                    if (devices.containsKey(address)) {
                        Log.d("ScanningActivity", "Device already in list - skipping");
                    } else {
                        devices.put(address, result.getDevice());
                        adapter.addDevice(result.getDevice(), true);
                        Log.d("ScanningActivity", "Adding device with address: " + address + " and name: " + name);
                    }
                } else {
                    Log.d("ScanningActivity", "Skipping device with unknown type: " + address);
                }
            } else {
                // Skipping device
                Log.d("ScanningActivity", "Skipping device with address: " + address + ", name: " + name);
            }
        }
    };


    private int getAppearance(ScanRecord scanRecord) {
        if (scanRecord == null) {
            return 0;
        }

        if (scanRecord.getDeviceName() != null && scanRecord.getDeviceName().startsWith("Contour")) {

            int i = 1;

        }

        byte[] scanBytes = scanRecord.getBytes();
        if (scanBytes == null) {
            return 0;
        }

        int appearance = 0;
        int i = 0;
        while (i < scanBytes.length - 1) {
            int length = scanBytes[i++];
            if (length == 0) break;

            int type = scanBytes[i++];
            if (type == 25) {
                // Appearance data is 2 bytes
                if (length >= 3) {
                    // Combine the two bytes (little-endian format as per BLE spec)
                    appearance = (scanBytes[i] & 0xFF) | ((scanBytes[i + 1] & 0xFF) << 8);
                    break; // Found the appearance, can stop searching
                }
            }
            i += (length - 1);
        }
        return appearance;
    }


    private void checkDevice(BluetoothDevice device) {

        Log.d("ScanningActivity", "Device: " + device.getAddress() + " : " + device.getName());

        // device.connectGatt(this, false, gattCallback);
        int type = device.getType();
        String typeName;
        switch (type) {
            case DEVICE_TYPE_CLASSIC:
                typeName = "Classic";
                break;
            case DEVICE_TYPE_LE:
                typeName = "LE";
                break;
            case DEVICE_TYPE_DUAL:
                typeName = "Dual";
                break;
            case DEVICE_TYPE_UNKNOWN:
                typeName = "Unknown";
                break;
            default:
                typeName = "Invalid type";
                break;
        }
        Log.d("ScanningActivity", "Device type: " + typeName);

        BluetoothClass bluetoothClass = device.getBluetoothClass();
        Log.d("ScanningActivity", "Bluetooth class: major = " + bluetoothClass.getMajorDeviceClass() + ", minor = " + (bluetoothClass.getDeviceClass() - bluetoothClass.getMajorDeviceClass()));


        int bondState = device.getBondState();
        String bondStateName;
        switch (bondState) {
            case BOND_NONE:
                bondStateName = "None";
                break;
            case BOND_BONDING:
                bondStateName = "Bonding";
                break;
            case BOND_BONDED:
                bondStateName = "Bonded";
                break;
            default:
                bondStateName = "Invalid state";
                break;
        }

        Log.d("ScanningActivity", "Bond state: " + bondStateName);

    }



    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Log.d("ScanningActivity", "onActivityResult called");
        Log.d("ScanningActivity", "Thread: " + Thread.currentThread().getName());

    }


    private class FindDevicesRunnable implements Runnable {

        @Override
        public void run() {

            Log.d("FindUnbondingDevicesRunnable", "run called with duration: " + ScanningActivity.SCAN_PERIOD);
            Log.d("FindUnbondingDevicesRunnable", "Thread: " + Thread.currentThread().getName());

            handler.postDelayed(() -> {
                Log.d("FindUnbondingDevicesRunnable", "Stopping scanner");
                Log.d("FindUnbondingDevicesRunnable", "Thread: " + Thread.currentThread().getName());
                MainActivity.getBluetoothLeScanner().stopScan(leScanCallback);
                TextView page_header = findViewById(R.id.scanning_header);
                page_header.setText("Devices found");
                isCommandBusy.set(false);
                handler.post(ScanningActivity.this::nextCommand);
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

            MainActivity.getBluetoothLeScanner().startScan(scanFilters, scanSettings, leScanCallback);

        }
    }




}
