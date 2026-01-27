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
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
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
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ScanningActivity extends Activity implements GlucoseConstants {


    private RecyclerView recyclerView;
    private DeviceListAdapter adapter;
    private List<BluetoothDevice> dataList = new ArrayList<>();

    private boolean scanning;

    private static final int SCAN_PERIOD = 3000;


    private HashMap<String, BluetoothDevice> devices = new HashMap<String, BluetoothDevice>();


    private Handler handler = new Handler(Looper.getMainLooper());


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d("ScanningActivity", "onCreate called");

        setContentView(R.layout.scanning);

        initDeviceList();
    }

    private void initDeviceList() {
        recyclerView = findViewById(R.id.device_list_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DeviceListAdapter(dataList);
        recyclerView.setAdapter(adapter);
    }


    @Override
    protected void onResume() {
        super.onResume();

        Log.d("ScanningActivity", "onResume called");

        findBondedDevices();
        findUnbondingDevices(SCAN_PERIOD);

    }

    private void findBondedDevices() {
        Log.d("ScanningActivity", "findBondedDevices called");
        Set<BluetoothDevice> bondedDevices = MainActivity.getBluetoothAdapter().getBondedDevices();

        if (bondedDevices.size() > 0) {

            for (BluetoothDevice device : bondedDevices) {

                checkDevice(device);

                if (device.getType() == BluetoothDevice.DEVICE_TYPE_LE) {
                    Log.d("ScanningActivity", "Connecting to GATT for device: " + device.getName());
                    BluetoothGatt bluetoothGatt = device.connectGatt(this, false, new CheckBondedDeviceBluetoothGattCallback(this), BluetoothDevice.TRANSPORT_LE);
                } else {
                    Log.d("ScanningActivity", "Skipping non-LE bonded device: " + device.getName());
                }
            }
        }
    }

    private void findUnbondingDevices(int duration) {
        Log.d("ScanningActivity", "startScanning called with duration: " + duration);

        handler.postDelayed(() -> {
            MainActivity.getBluetoothLeScanner().stopScan(leScanCallback);
            TextView page_header = findViewById(R.id.scanning_header);
            page_header.setText("Devices found");
        }, duration);

        //MainActivity.getBluetoothLeScanner().startScan(leScanCallback);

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


    private final ScanCallback leScanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            super.onScanResult(callbackType, result);

            Log.d("ScanCallback", "onScanResult called with callbackType: " + callbackType);

            String address = result.getDevice().getAddress();
            String name = result.getDevice().getName();
            if (!devices.containsKey(address)) {

                ScanRecord scanRecord = result.getScanRecord();
                List<ParcelUuid> serviceUuids = scanRecord.getServiceUuids();
                boolean foundGlucoseService = false;
                if (serviceUuids != null && serviceUuids.size() > 0) {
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
                    devices.put(address, result.getDevice());
                    adapter.addDevice(result.getDevice(), true);
                    Log.d("ScanningActivity", "Adding device with address: " + address + " and name: " + name);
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


    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d("ScanningActivity", "Gatt state: connected");
                gatt.discoverServices();
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.d("ScanningActivity", "Gatt state: disconnected");
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                List<BluetoothGattService> services = gatt.getServices();
                for (BluetoothGattService service : services) {
                    Log.d("ScanningActivity", "Service: " + service.getUuid().toString());
                    List<BluetoothGattCharacteristic> characteristics = service.getCharacteristics();
                    for (BluetoothGattCharacteristic characteristic : characteristics) {
                        Log.d("ScanningActivity", "Characteristic: " + characteristic.getUuid().toString());
                    }
                }

            }
        }
    };


    @Override
    protected void onPause() {
        super.onPause();
        Log.d("ScanningActivity", "onPause called");
    }


    @Override
    protected void onStop() {
        super.onStop();
        Log.d("ScanningActivity", "onStop called");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d("ScanningActivity", "onRestart called");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d("ScanningActivity", "onDestroy called");
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Log.d("ScanningActivity", "onActivityResult called");
    }


    private static class CheckBondedDeviceBluetoothGattCallback extends BluetoothGattCallback {

        private ScanningActivity caller;

        public CheckBondedDeviceBluetoothGattCallback(ScanningActivity caller) {
            this.caller = caller;
        }

        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            Log.d("CheckBondedDeviceBluetoothGattCallback", "onConnectionStateChange called. status = " + status + ", newState = " + newState);
            Log.d("CheckBondedDeviceBluetoothGattCallback", "device = " + gatt.getDevice().getName());
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                // successfully connected to the GATT Server
                boolean discoverServices = gatt.discoverServices();
                Log.d("CheckBondedDeviceBluetoothGattCallback", "Device: " + gatt.getDevice().getName() + " - Services discovered: " + discoverServices);
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (status == 133) {
                    // Device queried doesn't respond
                    // Add to list as disconnected device
                    Log.d("CheckBondedDeviceBluetoothGattCallback", "Device not connected");
                    caller.runOnUiThread(() -> caller.adapter.addDevice(gatt.getDevice(), false));
                }
                // disconnected from the GATT Server
                Log.d("CheckBondedDeviceBluetoothGattCallback", "disconnected state: " + newState);
                gatt.close();
            } else {
                Log.e("CheckBondedDeviceBluetoothGattCallback", "unknown state: " + newState);
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            super.onServicesDiscovered(gatt, status);
            Log.d("CheckBondedDeviceBluetoothGattCallback", "onServicesDiscovered called");
            List<BluetoothGattService> services = gatt.getServices();
            Log.d("CheckBondedDeviceBluetoothGattCallback", "Services discovered: " + services.size());
            services.forEach(s -> Log.d("CheckBondedDeviceBluetoothGattCallback", "Service found: " + s.getUuid()));
            boolean foundGlucoseService = services.stream().anyMatch(s -> s.getUuid().equals(UUID.fromString(GlucoseConstants.UUID_GLUCOSE_SERVICE)));
            if (foundGlucoseService) {
                Log.d("CheckBondedDeviceBluetoothGattCallback", "Found Glucose service - adding device");
                caller.runOnUiThread(() -> caller.adapter.addDevice(gatt.getDevice(), true));
            }
            gatt.disconnect();
            gatt.close();
        }
    }

}
