package whatever.glucose_bt_ble;

import static android.bluetooth.BluetoothDevice.BOND_BONDED;
import static android.bluetooth.BluetoothDevice.BOND_BONDING;
import static android.bluetooth.BluetoothDevice.BOND_NONE;
import static android.bluetooth.BluetoothDevice.DEVICE_TYPE_CLASSIC;
import static android.bluetooth.BluetoothDevice.DEVICE_TYPE_DUAL;
import static android.bluetooth.BluetoothDevice.DEVICE_TYPE_LE;
import static android.bluetooth.BluetoothDevice.DEVICE_TYPE_UNKNOWN;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStore;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.w3c.dom.Text;

import java.io.IOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

public class ReadDeviceActivity extends Activity implements ViewModelStoreOwner {


    private static final long DEVICE_MESSAGE_DELAY = 500;
    private BluetoothDevice device;

    private final ConcurrentLinkedQueue<Runnable> commandQueue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean isCommandBusy = new AtomicBoolean(false);

    private BluetoothGatt gatt = null;
    private BluetoothGattCharacteristic glucoseCharacteristic = null;

    private BluetoothGattCharacteristic glucoseFeatureCharacteristic = null;

    private BluetoothGattCharacteristic glucoseMeasurementCharacteristic = null;
    private BluetoothGattCharacteristic glucoseMeasurementContextCharacteristic = null;
    private BluetoothGattCharacteristic recordAccessControlPointCharacteristic = null;
    private int numberOfRecordsStored = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean requestedNumberOfRecords = false;
    private boolean requestedFirstRecord = false;
    private boolean requestedLastRecord = false;
    private boolean requestedAllRecords = false;

    private DeviceRecordsViewModel model = null;
    private ViewModelStore viewModelStore;

    private StatusListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d("ReadDeviceActivity", "onCreate called");

        setContentView(R.layout.read_device);

        device = getIntent().getParcelableExtra("selected_device");

        model = new ViewModelProvider(this).get(DeviceRecordsViewModel.class);

    }


    @Override
    protected void onResume() {
        super.onResume();

        Log.d("ReadDeviceActivity", "onResume called");

        TextView deviceName = findViewById(R.id.selected_device_name);
        deviceName.setText(device.getName());

        initStatusList();

        //checkDevice(device);

        if (device.getBondState() == BOND_NONE) {

            boolean createBondSuccess = device.createBond();// BluetoothDevice.TRANSPORT_LE);
            if (createBondSuccess) {
                Log.d("ReadDeviceActivity", "Bonding initialised");
            } else {
                Log.e("ReadDeviceActivity", "Bonding failed to initalise");
            }
            Log.d("ReadDeviceActivity", "createBond called with result: " + createBondSuccess);
            IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
            registerReceiver(bondStateReceiver, filter);
        } else if (device.getBondState() == BOND_BONDED) {
            readCharacteristics();
        }

        Button viewButton = findViewById(R.id.view_button);
        viewButton.setOnClickListener(v -> {
            Intent intent = new Intent(ReadDeviceActivity.this, ViewAllRecordsActivity.class);
            intent.putExtra("selected_device_name", device.getName());
            startActivity(intent);
        });

        Button storeButton = findViewById(R.id.store_button);
        storeButton.setOnClickListener(v -> {
            storeRecords();
        });

    }

    private void initStatusList() {

        RecyclerView recyclerView = findViewById(R.id.status_list);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new StatusListAdapter();
        recyclerView.setAdapter(adapter);
    }

    private void storeRecords() {

        Log.d("ReadDeviceActivity", "storeRecords called");

        boolean fileExists = GlucoseMeterReaderApp.hasExistingMeasurementsFile(getApplication());

        if (!fileExists) {
            Log.d("ReadDeviceActivity", "No measurements file found");

            writeMeasurementsToNewFile();
            Toast.makeText(this, "Measurements stored", Toast.LENGTH_LONG).show();


        } else {
            Log.d("ReadDeviceActivity", "Measurements file found");

            boolean measurementsExist = GlucoseMeterReaderApp.hasExistingMeasurements(getApplication(), device.getAddress());

            if (measurementsExist) {
                Log.d("ReadDeviceActivity", "Measurements already exist");

                AlertDialog.Builder builder = new AlertDialog.Builder(this);

                builder.setTitle("Confirm Action");
                builder.setMessage("Existing measurements are stored for this device. You can merge or overwrite the measurements.");

                builder.setPositiveButton("Merge", (dialog, which) -> {
                    mergeMeasurementsToFile();
                    dialog.dismiss();
                    Toast.makeText(this, "Merge button clicked", Toast.LENGTH_LONG).show();
                });

                builder.setNeutralButton("Overwrite", (dialog, which) -> {
                    overwriteMeasurementsToFile();
                    dialog.dismiss();
                    Toast.makeText(this, "Overwrite button clicked", Toast.LENGTH_LONG).show();
                });


                builder.setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                    Toast.makeText(this, "Cancel button clicked", Toast.LENGTH_LONG).show();
                });

                AlertDialog dialog = builder.create();
                dialog.show();

                return;
            }

            Log.d("ReadDeviceActivity", "Measurements do not exist");
            writeMeasurementsToFile();
            Log.d("ReadDeviceActivity", "Measurements written to file");


        }


    }

    private void writeMeasurementsToFile() {

        Log.d("ReadDeviceActivity", "writeMeasurementsToFile called");


        GMDeviceMeasurements storedDeviceMeasurements = GlucoseMeterReaderApp.getStoredMeasurements(getApplication());
        GMDeviceMeasurements newDeviceMeasurements = getMeasurements();
        storedDeviceMeasurements.getDeviceList().add(newDeviceMeasurements.getDeviceList().get(0));


        Path path = Paths.get(this.getFilesDir() + "/" + GlucoseMeterReaderApp.MEASUREMENTS_FILENAME);

        try (Writer writer = Files.newBufferedWriter(path)) {
            GlucoseMeterReaderApp.gson.toJson(storedDeviceMeasurements, writer);
            writer.close();
            Toast.makeText(this, "Measurements stored", Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Log.e("ReadDeviceActivity", "Failed to write to file", e);

        }
    }

    private void overwriteMeasurementsToFile() {

        Log.d("ReadDeviceActivity", "overwriteMeasurementsToFile called");

        GMDeviceMeasurements storedDeviceMeasurements = GlucoseMeterReaderApp.getStoredMeasurements(getApplication());
        GMDeviceMeasurements newDeviceMeasurements = getMeasurements();

        // Remove old measurements for this device
        storedDeviceMeasurements.getDeviceList().removeIf(d -> d.getAddress().equals(device.getAddress()));

        // Add new measurements for this device
        storedDeviceMeasurements.getDeviceList().add(newDeviceMeasurements.getDeviceList().get(0));

        Path path = Paths.get(this.getFilesDir() + "/" + GlucoseMeterReaderApp.MEASUREMENTS_FILENAME);

        try (Writer writer = Files.newBufferedWriter(path)) {
            GlucoseMeterReaderApp.gson.toJson(storedDeviceMeasurements, writer);
            writer.close();
            Log.d("ReadDeviceActivity", "Measurements overwritten to file for device: " + device.getAddress());

            Toast.makeText(this, "Measurements stored", Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Log.e("ReadDeviceActivity", "Failed to write to file", e);

        }
    }


    private void mergeMeasurementsToFile() {

        Log.d("ReadDeviceActivity", "mergeMeasurementsToFile called");

        GMDeviceMeasurements storedDeviceMeasurements = GlucoseMeterReaderApp.getStoredMeasurements(getApplication());
        GMDeviceMeasurements newDeviceMeasurements = getMeasurements();

        int countOldMeasurements = storedDeviceMeasurements.getDeviceList().stream()
                .filter(d -> d.getAddress().equals(device.getAddress()))
                .findFirst()
                .map(GMDevice::getMeasurements)
                .map(Collection::size)
                .orElse(0);

        int countNewMeasurements = newDeviceMeasurements.getDeviceList().get(0).getMeasurements().size();

        // Read all stored measurements for device
        Set<GMMeasurement> allMeasurements = storedDeviceMeasurements.getDeviceList()
                .stream()
                .filter(d -> d.getAddress().equals(device.getAddress()))
                .map(GMDevice::getMeasurements)
                .flatMap(Collection::stream)
                .collect(Collectors.toSet());

        // Add all new measurements for device
        allMeasurements.addAll(newDeviceMeasurements.getDeviceList().get(0).getMeasurements());

        // Replace all measurements for this device
        storedDeviceMeasurements.getDeviceList().stream().filter(d -> d.getAddress().equals(device.getAddress()))
                .forEach(d -> d.setMeasurements(new ArrayList<>(allMeasurements)));

        int countMergedMeasurements = storedDeviceMeasurements.getDeviceList().stream()
                .filter(d -> d.getAddress().equals(device.getAddress()))
                .findFirst()
                .map(GMDevice::getMeasurements)
                .map(Collection::size)
                .orElse(0);

        Log.d("ReadDeviceActivity", "count old measurements: " + countOldMeasurements);
        Log.d("ReadDeviceActivity", "count new measurements: " + countNewMeasurements);
        Log.d("ReadDeviceActivity", "count merged measurements: " + countMergedMeasurements);

        Path path = Paths.get(this.getFilesDir() + "/" + GlucoseMeterReaderApp.MEASUREMENTS_FILENAME);

        try (Writer writer = Files.newBufferedWriter(path)) {
            GlucoseMeterReaderApp.gson.toJson(storedDeviceMeasurements, writer);
            writer.close();
            Toast.makeText(this, "Measurements stored", Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Log.e("ReadDeviceActivity", "Failed to write to file", e);

        }
    }


    private void writeMeasurementsToNewFile() {

        Log.d("ReadDeviceActivity", "writeMeasurementsToNewFile called");

        Path path = Paths.get(this.getFilesDir() + "/" + GlucoseMeterReaderApp.MEASUREMENTS_FILENAME);

        try (Writer writer = Files.newBufferedWriter(path)) {
            GlucoseMeterReaderApp.gson.toJson(getMeasurements(), writer);
            writer.close();
        } catch (IOException e) {
            Log.e("ReadDeviceActivity", "Failed to write to file", e);

        }

    }


    private GMDeviceMeasurements getMeasurements() {
        Log.d("ReadDeviceActivity", "getMeasurements called");

        List<GMMeasurement> gmMeasurementList = GlucoseMeterReaderApp.allRecords;
        gmMeasurementList.sort(Comparator.comparing(GMMeasurement::getTs));
        GMDevice gmdevice = new GMDevice(device.getAddress(), device.getName(), gmMeasurementList);
        List<GMDevice> gmDeviceList = new ArrayList<>();
        gmDeviceList.add(gmdevice);
        return new GMDeviceMeasurements(gmDeviceList);

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d("ReadDeviceActivity", "onDestroy called");

        try {
            unregisterReceiver(bondStateReceiver);
        } catch (Exception e) {
            // Handle if receiver wasn't registered
        }

        if (gatt != null) {
            gatt.disconnect();
            gatt.close();
            gatt = null;
        }

        commandQueue.clear();
        isCommandBusy.set(false);
    }

    private void readCharacteristics() {
        Log.d("ReadDeviceActivity", "readCharacteristics called");

        handler.post(() -> enqueueCommand(connectGattRunnable));
    }


    private void enqueueCommand(Runnable command) {
        Log.d("ReadDeviceActivity", "enqueueCommand");
        Log.d("ReadDeviceActivity", "Thread: " + Thread.currentThread().getName());
        Log.d("ReadDeviceActivity", "isCommandBusy: " + isCommandBusy);

        commandQueue.add(command);
        if (!isCommandBusy.get()) {
            handler.post(this::nextCommand);
        }
    }

    private void nextCommand() {
        Log.d("ReadDeviceActivity", "nextCommand");
        Log.d("ReadDeviceActivity", "Thread: " + Thread.currentThread().getName());
        Log.d("ReadDeviceActivity", "isCommandBusy: " + isCommandBusy);
        if (isCommandBusy.get()) return;

        Runnable command = commandQueue.poll();
        if (command != null) {
            handler.post(() -> {
                isCommandBusy.set(true);
                command.run();
            });
        }
    }

    private void resetQueue() {
        Log.d("ReadDeviceActivity", "Thread: " + Thread.currentThread().getName());
        handler.post(commandQueue::clear);
    }


    private void checkDevice(BluetoothDevice device) {

        Log.d("ReadDeviceActivity", "checkDevice called");
        Log.d("ReadDeviceActivity", "Thread: " + Thread.currentThread().getName());
        Log.d("ReadDeviceActivity", "Device: " + device.getAddress() + " : " + device.getName());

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
        Log.d("ReadDeviceActivity", "Device type: " + typeName);

        BluetoothClass bluetoothClass = device.getBluetoothClass();
        Log.d("ReadDeviceActivity", "Bluetooth class: " + bluetoothClass.getDeviceClass());

        int bondState = device.getBondState();
        String bondStateName;
        boolean bondedSuccess;
        switch (bondState) {
            case BOND_NONE:
                bondStateName = "None";
                //bondedSuccess = device.createBond();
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

        Log.d("ReadDeviceActivity", "Bond state: " + bondStateName);

    }


    private final BroadcastReceiver bondStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.d("ReadDeviceActivity", "onReceive called");
            Log.d("ReadDeviceActivity", "Thread: " + Thread.currentThread().getName());

            final String action = intent.getAction();

            if (BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action)) {
                final int state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR);

                String bondStateName;
                switch (state) {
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
                Log.d("ReadDeviceActivity", "state: " + bondStateName);


                final int prevState = intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, BluetoothDevice.ERROR);
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);

                if (state == BluetoothDevice.BOND_BONDED) {
                    // Device has bonded successfully.
                    Log.d("ReadDeviceActivity", "Bonded");
                    readCharacteristics();
                } else if (state == BluetoothDevice.BOND_NONE) {
                    // Bonding failed or was canceled.
                    Log.e("ReadDeviceActivity", "Not bonded");
                }
            }
        }
    };

    public BluetoothGattCharacteristic getGlucoseCharacteristic() {
        return glucoseCharacteristic;
    }

    public void setGlucoseCharacteristic(BluetoothGattCharacteristic glucoseCharacteristic) {
        this.glucoseCharacteristic = glucoseCharacteristic;
    }

    @NonNull
    @Override
    public ViewModelStore getViewModelStore() {
        if (viewModelStore == null) {
            viewModelStore = new ViewModelStore();
        }
        return viewModelStore;
    }

    private class CheckCharacteristicsDeviceBluetoothGattCallback extends BluetoothGattCallback {

        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onConnectionStateChange called. status = " + status + ", newState = " + newState);
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Thread: " + Thread.currentThread().getName());
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "device = " + gatt.getDevice().getName());
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                gatt.requestMtu(517);
                // successfully connected to the GATT Server
                handler.post(() -> {
                    adapter.addStatus("Connected");
                    isCommandBusy.set(false);
                    enqueueCommand(discoverServicesRunnable);
                });
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                // TODO: handle gracefully
                if (status == 133) {

                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "GATT error");
                    fail();
                }
                // disconnected from the GATT Server
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "disconnected state: " + newState);
                handler.post(() -> {
                    adapter.addStatus("Disconnected");
                    isCommandBusy.set(false);
                    enqueueCommand(closeGATTRunnable);
                });

            } else {
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "unknown state: " + newState);
            }
        }

        @Override
        public void onMtuChanged(BluetoothGatt gatt, int mtu, int status) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "MTU changed to: " + mtu);
                // Store this 'mtu' value and use it for subsequent data transfers (e.g., determining max payload size for write operations)
                // You might typically proceed to discover services here:
                // gatt.discoverServices();
            } else {
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "MTU change request failed with status: " + status);
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            super.onServicesDiscovered(gatt, status);
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onServicesDiscovered called");
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Thread: " + Thread.currentThread().getName());

            List<BluetoothGattService> services = gatt.getServices();
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Services discovered: " + services.size());
            services.forEach(s -> Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Service found: " + s.getUuid()));
            boolean foundGlucoseService = services.stream().anyMatch(s -> s.getUuid().equals(UUID.fromString(GlucoseConstants.UUID_GLUCOSE_SERVICE)));

            BluetoothGattService glucoseService = services.stream()
                    .filter(s -> s.getUuid().equals(UUID.fromString(GlucoseConstants.UUID_GLUCOSE_SERVICE)))
                    .findAny()
                    .orElse(null);

            if (foundGlucoseService) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Found Glucose service");

                if (glucoseService == null) {
                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "Glucose service has no characteristics");
                    handler.post(() -> {
                        enqueueCommand(disconnectGATTRunnable);
                        enqueueCommand(closeGATTRunnable);
                    });
                    return;
                }
                glucoseService.getCharacteristics().forEach(c -> Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Characteristic: " + c.getUuid().toString()));

                for (BluetoothGattCharacteristic characteristic : glucoseService.getCharacteristics()) {
                    if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_GLUCOSE_FEATURE_CHARACTERISTIC)) {
                        glucoseFeatureCharacteristic = characteristic;
                    } else if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_GLUCOSE_MEASUREMENT_CHARACTERISTIC)) {
                        glucoseMeasurementCharacteristic = characteristic;
                    } else if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_GLUCOSE_MEASUREMENT_CONTEXT_CHARACTERISTIC)) {
                        glucoseMeasurementContextCharacteristic = characteristic;
                    } else if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_RECORD_ACCESS_CONTROL_POINT_CHARACTERISTIC)) {
                        recordAccessControlPointCharacteristic = characteristic;
                    } else {
                        Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Unknown characteristic: " + characteristic.getUuid());
                    }
                }

                if (glucoseMeasurementCharacteristic == null || recordAccessControlPointCharacteristic == null || glucoseFeatureCharacteristic == null) {
                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "Required characteristics not found");
                } else {
                    handler.post(() -> {
                        adapter.addStatus("Starting comms with device");
                        enqueueCommand(readGlucoseFeatureRunnable);
                        enqueueCommand(indicateRACPRunnable);
                        enqueueCommand(notifyMeasurementRunnable);
                        if (glucoseMeasurementContextCharacteristic != null) {
                            enqueueCommand(notifyMeasurementContextRunnable);
                        }
                        enqueueCommand(requestNumberOfRecordsRunnable);
                        enqueueCommand(requestFirstRecordRunnable);
                        enqueueCommand(requestLastRecordRunnable);
                        enqueueCommand(requestAllRecordsRunnable);
                        isCommandBusy.set(false);
                        nextCommand();
                    });
                }
            }
        }

        @Override
        public void onDescriptorWrite(BluetoothGatt gatt, BluetoothGattDescriptor descriptor, int status) {
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onDescriptorWrite called");
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Thread: " + Thread.currentThread().getName());

            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onDescriptorWrite success");
                handler.post(() -> {
                    isCommandBusy.set(false);
                    nextCommand();
                });
            } else {
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onDescriptorWrite fail");
                handler.post(() -> isCommandBusy.set(false));
                fail();
            }
        }

        @Override
        public void onCharacteristicWrite(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, int status) {
            super.onCharacteristicWrite(gatt, characteristic, status);

            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicWrite called");
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Thread: " + Thread.currentThread().getName());

            if (status != BluetoothGatt.GATT_SUCCESS) {
                // Write operation failed, handle the error based on the status code
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicWrite - Write failed. Characteristic: " + characteristic.getUuid() + ", Status: " + status);
                fail();
            }

        }


        @Override
        public void onCharacteristicRead(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, int status) {
            super.onCharacteristicRead(gatt, characteristic, status);

            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicRead called");
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Thread: " + Thread.currentThread().getName());

            if (status == BluetoothGatt.GATT_SUCCESS) {
                byte[] value = characteristic.getValue();
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicRead values: " + Arrays.toString(value));
                processGlucoseFeatures(value);
                handler.post(() -> {
                    isCommandBusy.set(false);
                    nextCommand();
                });
            } else {
                // Handle the error (e.g., log the status code)
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicRead - Write failed. Characteristic: " + characteristic.getUuid() + ", Status: " + status);
                fail();
            }
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic) {
            super.onCharacteristicChanged(gatt, characteristic);

            byte[] values = characteristic.getValue();

            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged called. characteristic: " + characteristic.getUuid().toString() + ", values: " + Arrays.toString(values));
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Thread: " + Thread.currentThread().getName());

            if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_RECORD_ACCESS_CONTROL_POINT_CHARACTERISTIC)) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPoint characteristic");

                if (requestedNumberOfRecords) {
                    if (values.length != 4) {
                        Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - invalid number of bytes: " + values.length);
                        fail();
                    }
                    if (values[0] == GlucoseConstants.OP_CODE_NUMBER_OF_STORED_RECORDS_RESPONSE && values[1] == 0) {
                        GlucoseMeterReaderApp.numberOfRecordsStored = values[2] + (values[3] << 8);

                        Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - # records: " + numberOfRecordsStored);
                        requestedNumberOfRecords = false;
                        handler.post(() -> {
                            adapter.addStatus("Found " + GlucoseMeterReaderApp.numberOfRecordsStored  + " records");
                            isCommandBusy.set(false);
                            nextCommand();
                        });
                    } else {
                        Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - invalid op code or operator. Expected [5,0]: values: " + Arrays.toString(characteristic.getValue()));
                        fail();
                    }

                } else if (values[0] == GlucoseConstants.OP_CODE_REQUEST_RESPONSE_CODE && values[1] == 0) {
                    // Read all records success
                    if (values[2] == 1 && values[3] == 1) {
                        if (requestedAllRecords) {
                            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - read all records: success");
                            //model.setDeviceRecords(allRecords);
                            requestedAllRecords = false;
                            handler.post(() -> {
                                adapter.addStatus("Read all records");
                                ConstraintLayout buttonRow = findViewById(R.id.button_row);
                                buttonRow.setVisibility(View.VISIBLE);
                                //setText();
                                enqueueCommand(disconnectGATTRunnable);
                                enqueueCommand(closeGATTRunnable);
                                isCommandBusy.set(false);
                                nextCommand();
                            });
                        } else if (requestedFirstRecord) {
                            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - read first record: success");
                            requestedFirstRecord = false;
                            handler.post(() -> {
                                isCommandBusy.set(false);
                                nextCommand();
                            });
                        } else if (requestedLastRecord) {
                            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - read last record: success");
                            requestedLastRecord = false;
                            handler.post(() -> {
                                isCommandBusy.set(false);
                                nextCommand();
                            });
                        }
                    } else {
                        Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - error: " + Arrays.toString(characteristic.getValue()));
                        handler.post(() -> {
                            resetQueue();
                            isCommandBusy.set(false);
                            enqueueCommand(closeGATTRunnable);
                        });
                    }
                } else {
                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - error: " + Arrays.toString(characteristic.getValue()));
                    handler.post(() -> {
                        resetQueue();
                        isCommandBusy.set(false);
                        enqueueCommand(closeGATTRunnable);
                    });
                }
            } else if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_GLUCOSE_MEASUREMENT_CHARACTERISTIC)) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - GlucoseMeasurement characteristic");
                if (requestedAllRecords) {
                    GlucoseMeterReaderApp.allRecords.add(parseRecord(characteristic.getValue()));
                } else if (requestedFirstRecord) {
                    GlucoseMeterReaderApp.firstRecord = parseRecord(characteristic.getValue());
                    handler.post(() -> {
                        adapter.addStatus("Found first record");
                    });
                } else if (requestedLastRecord) {
                    GlucoseMeterReaderApp.lastRecord = parseRecord(characteristic.getValue());
                    handler.post(() -> {
                        adapter.addStatus("Found last record");
                        TextView lastMeasurement = findViewById(R.id.last_measurement);
                        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                        String formatDateTime = GlucoseMeterReaderApp.lastRecord.getTs().format(formatter);
                        lastMeasurement.setText("Last measurement: \r\n" + formatDateTime + "\r\n" + roundFloat(GlucoseMeterReaderApp.lastRecord.getVal()) + " mmol/L");
                        lastMeasurement.setVisibility(View.VISIBLE);
                    });
                } else {
                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - GlucoseMeasurement characteristic - error: " + Arrays.toString(characteristic.getValue()));
                    fail();
                }
            } else if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_GLUCOSE_MEASUREMENT_CONTEXT_CHARACTERISTIC)) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - GlucoseMeasurementContextCharacteristicUUID");
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged: value = " + Arrays.toString(characteristic.getValue()));
            } else {
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged called with unknown UUID");
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged: uuid: " + characteristic.getUuid().toString() + ", value = " + Arrays.toString(characteristic.getValue()));
                handler.post(() -> {
                    isCommandBusy.set(false);
                    enqueueCommand(closeGATTRunnable);
                });
            }
        }
    }

    private void processGlucoseFeatures(byte[] value) {
        int lo = value[0] & 0xFF;
        int hi = value[1] & 0xFF;

        boolean lowBatteryDetectionDuringMeasurement = (lo & 1) == 1;
        boolean sensorMalfunctionDetection = (lo & 2) == 2;
        boolean sensorSampleSize = (lo & 4) == 4;
        boolean sensorStripInsertionErrorDetection = (lo & 8) == 8;
        boolean sensorStripTypeErrorDetection = (lo & 16) == 16;
        boolean sensorResultHighLowDetection = (lo & 32) == 32;
        boolean sensorTemperatureHighLowDetection = (lo & 64) == 64;
        boolean sensorReadInterruptDetection = (lo & 128) == 128;

        boolean generalDeviceFault = (hi & 1) == 1;
        boolean timeFault = (hi & 2) == 2;
        boolean multipleBond = (hi & 4) == 4;

        Log.d("ReadDeviceActivity", "processGlucoseFeatures called - lowBatteryDetectionDuringMeasurement: " + lowBatteryDetectionDuringMeasurement + ", sensorMalfunctionDetection: " + sensorMalfunctionDetection + ", sensorSampleSize: " + sensorSampleSize + ", sensorStripInsertionErrorDetection: " + sensorStripInsertionErrorDetection + ", sensorStripTypeErrorDetection: " + sensorStripTypeErrorDetection + ", sensorResultHighLowDetection: " + sensorResultHighLowDetection + ", sensorTemperatureHighLowDetection: " + sensorTemperatureHighLowDetection + ", sensorReadInterruptDetection: " + sensorReadInterruptDetection + ", generalDeviceFault: " + generalDeviceFault + ", timeFault: " + timeFault + ", multipleBond: " + multipleBond);
    }

    private void fail() {
        Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "fail called");
        Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Thread: " + Thread.currentThread().getName());

        finish();
    }

    private GMMeasurement parseRecord(byte[] data) {
        int flags = data[0] & 0xFF;

        boolean timeOffsetFieldPresent = (flags & 1) == 1;
        boolean glucoseConcentrationAndTypeSampleLocationPresent = (flags & 2) == 2;
        boolean glucoseConcentrationInUnitsOfMolPerL = (flags & 4) == 4;
        boolean sensorStatusAnnunciationIncluded = (flags & 8) == 8;
        boolean includesContextualInformation = (flags & 16) == 16;

        int seqNo = (data[1] & 0xFF) | ((data[2] & 0xFF) << 8);
        int year = (data[3] & 0xFF) | ((data[4] & 0xFF) << 8);
        int month = data[5] & 0xFF;
        int day = data[6] & 0xFF;
        int hour = data[7] & 0xFF;
        int minute = data[8] & 0xFF;
        int second = data[9] & 0xFF;

        LocalDateTime timestamp = LocalDateTime.of(year, month, day, hour, minute, second);

        if (timeOffsetFieldPresent) {
            var timeOffset = (data[10] & 0xFF) | ((data[11] & 0xFF) << 8);
            timestamp = timestamp.plusMinutes(timeOffset);
        }

        float glucoseConcentration = timeOffsetFieldPresent ? convertMedFloat16(data[13], data[12], glucoseConcentrationInUnitsOfMolPerL) : convertMedFloat16(data[11], data[10], glucoseConcentrationInUnitsOfMolPerL);

        Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "flags: " + flags + ", seqNo: " + seqNo + ", date/time: " + timestamp.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + ", value: " + glucoseConcentration);
        Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "flags: timeOffsetFieldPresent = " + timeOffsetFieldPresent + ", glucoseConcentrationAndTypeSampleLocationPresent = " + glucoseConcentrationAndTypeSampleLocationPresent + ", glucoseConcentrationInUnitsOfMolPerL = " + glucoseConcentrationInUnitsOfMolPerL + ", sensorStatusAnnunciationIncluded = " + sensorStatusAnnunciationIncluded + ", includesContextualInformation = " + includesContextualInformation);

        return new GMMeasurement(seqNo, timestamp, glucoseConcentration, includesContextualInformation ? "maybe" : "");
    }


    private static float convertMedFloat16(byte hi, byte lo, boolean glucoseConcentrationInUnitsOfMolPerL) {
        // Get exponent from hi byte - first 4 bits, handling sign in conversion
        int exp = (hi & 0xFF) >>> 4;
        if ((exp & 0x8) != 0) {
            exp = -((exp ^ 0xF) + 1);
        }

        // Get mantissa from lo + hi 4 bits
        int mantissa = (lo & 0xFF) | ((hi & 0x0F) << 8);
        if ((mantissa & 0x0800) != 0) {
            // check if 12th bit is 1
            // mantissa is negative, sign extend
            Log.d("convertMedFloat16", "mantissa is negative");
            mantissa |= 0xFFFFF000;
        }

        if (glucoseConcentrationInUnitsOfMolPerL) {
            // Convert to float, adjusting exponent, base value is in mol/L - converting to mmol/L
            return (float) (mantissa * Math.pow(10, exp + 3));
        } else {
            // Convert to float, adjusting exponent, base value is in kg/L - converting to mmol/L
            return (float) (mantissa * Math.pow(10, exp) * 5550);
        }
    }


    final Runnable connectGattRunnable = () -> {
        Log.d("connectGattRunnable", "run called");
        Log.d("connectGattRunnable", "Thread: " + Thread.currentThread().getName());

        Log.d("connectGattRunnable", "isCommandBusy: " + isCommandBusy);

        gatt = device.connectGatt(null, false, new CheckCharacteristicsDeviceBluetoothGattCallback());
        Log.d("connectGattRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("connectGattRunnable", "run finished");
    };

    final Runnable discoverServicesRunnable = () -> {
        Log.d("discoverServicesRunnable", "run called");
        Log.d("discoverServicesRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("discoverServicesRunnable", "isCommandBusy: " + isCommandBusy);
        boolean success = gatt.discoverServices();

        if (!success) {
            Log.e("indicateRACPRunnable", "discover services failed for device: " + gatt.getDevice().getName());
            fail();
        }
        Log.d("discoverServicesRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("discoverServicesRunnable", "run finished");
    };

    final Runnable disconnectGATTRunnable = () -> {
        Log.d("disconnectGATTRunnable", "run called");
        Log.d("disconnectGATTRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("disconnectGATTRunnable", "isCommandBusy: " + isCommandBusy);
        gatt.disconnect();
        Log.d("disconnectGATTRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("disconnectGATTRunnable", "run finished");
    };

    final Runnable closeGATTRunnable = () -> {
        Log.d("closeGATTRunnable", "run called");
        Log.d("closeGATTRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("closeGATTRunnable", "isCommandBusy: " + isCommandBusy);
        gatt.close();
        Log.d("closeGATTRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("closeGATTRunnable", "run finished");
    };

    final Runnable indicateRACPRunnable = () -> {
        Log.d("indicateRACPRunnable", "run called");
        Log.d("indicateRACPRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("indicateRACPRunnable", "isCommandBusy: " + isCommandBusy);

        try {
            TimeUnit.MILLISECONDS.sleep(DEVICE_MESSAGE_DELAY); // Pauses for 1 second
        } catch (InterruptedException e) {
            // Handle the exception if the thread is interrupted
            Thread.currentThread().interrupt(); // Restore the interrupted status
            Log.d("indicateRACPRunnable", "Thread was interrupted: " + e.getMessage());
        }


        gatt.setCharacteristicNotification(recordAccessControlPointCharacteristic, true);
        if (recordAccessControlPointCharacteristic.getDescriptors().size() > 1) {
            Log.e("indicateRACPRunnable", "More than one descriptor found for recordAccessControlPointCharacteristic");
            fail();
        }

        BluetoothGattDescriptor descriptor = recordAccessControlPointCharacteristic.getDescriptors().get(0);
        descriptor.setValue(BluetoothGattDescriptor.ENABLE_INDICATION_VALUE);
        boolean success = gatt.writeDescriptor(descriptor);
        if (!success) {
            Log.e("indicateRACPRunnable", "write descriptor failed");
            fail();
        }
        Log.d("indicateRACPRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("indicateRACPRunnable", "run finished");
    };


    final Runnable notifyMeasurementRunnable = () -> {
        Log.d("notifyMeasurementRunnable", "run called");
        Log.d("notifyMeasurementRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("notifyMeasurementRunnable", "isCommandBusy: " + isCommandBusy);

        try {
            TimeUnit.MILLISECONDS.sleep(DEVICE_MESSAGE_DELAY); // Pauses for 1 second
        } catch (InterruptedException e) {
            // Handle the exception if the thread is interrupted
            Thread.currentThread().interrupt(); // Restore the interrupted status
            Log.d("notifyMeasurementRunnable", "Thread was interrupted: " + e.getMessage());
        }

        if (glucoseMeasurementCharacteristic.getDescriptors().size() > 1) {
            Log.e("indicateRACPRunnable", "More than one descriptor found for glucoseMeasurementCharacteristic");
            fail();
        }
        gatt.setCharacteristicNotification(glucoseMeasurementCharacteristic, true);
        BluetoothGattDescriptor descriptor = glucoseMeasurementCharacteristic.getDescriptors().get(0);
        descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
        boolean success = gatt.writeDescriptor(descriptor);
        if (!success) {
            Log.e("notifyMeasurementRunnable", "write descriptor failed");
            fail();
        }
        Log.d("notifyMeasurementRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("notifyMeasurementRunnable", "run finished");
    };

    final Runnable notifyMeasurementContextRunnable = () -> {
        Log.d("notifyMeasurementContextRunnable", "run called");
        Log.d("notifyMeasurementContextRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("notifyMeasurementContextRunnable", "isCommandBusy: " + isCommandBusy);

        try {
            TimeUnit.MILLISECONDS.sleep(DEVICE_MESSAGE_DELAY); // Pauses for 1 second
        } catch (InterruptedException e) {
            // Handle the exception if the thread is interrupted
            Thread.currentThread().interrupt(); // Restore the interrupted status
            Log.d("notifyMeasurementContextRunnable", "Thread was interrupted: " + e.getMessage());
        }

        if (glucoseMeasurementContextCharacteristic.getDescriptors().size() > 1) {
            Log.e("indicateRACPRunnable", "More than one descriptor found for glucoseMeasurementContextCharacteristic");
            fail();
        }
        gatt.setCharacteristicNotification(glucoseMeasurementContextCharacteristic, true);
        BluetoothGattDescriptor descriptor = glucoseMeasurementContextCharacteristic.getDescriptors().get(0);
        descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
        boolean success = gatt.writeDescriptor(descriptor);
        if (!success) {
            Log.e("notifyMeasurementContextRunnable", "write descriptor failed");
            fail();
        }

        Log.d("notifyMeasurementContextRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("notifyMeasurementContextRunnable", "run finished");
    };


    final Runnable requestNumberOfRecordsRunnable = () -> {
        Log.d("requestNumberOfRecordsRunnable", "run called");
        Log.d("requestNumberOfRecordsRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("requestNumberOfRecordsRunnable", "isCommandBusy: " + isCommandBusy);

        try {
            TimeUnit.MILLISECONDS.sleep(DEVICE_MESSAGE_DELAY); // Pauses for 1 second
        } catch (InterruptedException e) {
            // Handle the exception if the thread is interrupted
            Thread.currentThread().interrupt(); // Restore the interrupted status
            Log.d("requestNumberOfRecordsRunnable", "Thread was interrupted: " + e.getMessage());
        }

        byte[] dataToWrite = {GlucoseConstants.OP_CODE_REPORT_NUMBER_OF_STORED_RECORDS, GlucoseConstants.OPERATOR_ALL_RECORDS};
        recordAccessControlPointCharacteristic.setValue(dataToWrite);
        recordAccessControlPointCharacteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        boolean success = gatt.writeCharacteristic(recordAccessControlPointCharacteristic);

        if (!success) {
            Log.e("requestNumberOfRecordsRunnable", "write characteristic failed");
            fail();
        }

        requestedNumberOfRecords = true;
        Log.d("requestNumberOfRecordsRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("requestNumberOfRecordsRunnable", "run finished");
    };

    final Runnable requestAllRecordsRunnable = () -> {
        Log.d("requestAllRecordsRunnable", "run called");
        Log.d("requestAllRecordsRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("requestAllRecordsRunnable", "isCommandBusy: " + isCommandBusy);

        try {
            TimeUnit.MILLISECONDS.sleep(DEVICE_MESSAGE_DELAY); // Pauses for 1 second
        } catch (InterruptedException e) {
            // Handle the exception if the thread is interrupted
            Thread.currentThread().interrupt(); // Restore the interrupted status
            Log.d("requestAllRecordsRunnable", "Thread was interrupted: " + e.getMessage());
        }

        byte[] dataToWrite = {GlucoseConstants.OP_CODE_REPORT_STORED_RECORDS, GlucoseConstants.OPERATOR_ALL_RECORDS};
        recordAccessControlPointCharacteristic.setValue(dataToWrite);
        recordAccessControlPointCharacteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        boolean success = gatt.writeCharacteristic(recordAccessControlPointCharacteristic);
        if (!success) {
            Log.e("requestAllRecordsRunnable", "write failed");
            fail();
        }

        GlucoseMeterReaderApp.allRecords.clear();

        requestedAllRecords = true;
        adapter.addStatus("Reading all records");

        Log.d("requestAllRecordsRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("requestAllRecordsRunnable", "run finished");
    };

    final Runnable requestLastRecordRunnable = () -> {
        Log.d("requestLastRecordRunnable", "run called");
        Log.d("requestLastRecordRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("requestLastRecordRunnable", "isCommandBusy: " + isCommandBusy);

        try {
            TimeUnit.MILLISECONDS.sleep(DEVICE_MESSAGE_DELAY); // Pauses for 1 second
        } catch (InterruptedException e) {
            // Handle the exception if the thread is interrupted
            Thread.currentThread().interrupt(); // Restore the interrupted status
            Log.d("requestLastRecordRunnable", "Thread was interrupted: " + e.getMessage());
        }

        byte[] numRecords = {(byte) (numberOfRecordsStored & 0xFF), (byte) (numberOfRecordsStored >>> 8)};
        byte[] dataToWrite = {GlucoseConstants.OP_CODE_REPORT_STORED_RECORDS, GlucoseConstants.OPERATOR_LAST_RECORD}; //, 1, numRecords[0], numRecords[1]};
        recordAccessControlPointCharacteristic.setValue(dataToWrite);
        recordAccessControlPointCharacteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        boolean success = gatt.writeCharacteristic(recordAccessControlPointCharacteristic);
        if (!success) {
            Log.e("requestLastRecordRunnable", "write failed");
            fail();
        }

        requestedLastRecord = true;

        Log.d("requestLastRecordRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("requestLastRecordRunnable", "run finished");
    };

    final Runnable requestFirstRecordRunnable = () -> {
        Log.d("requestFirstRecordRunnable", "run called");
        Log.d("requestFirstRecordRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("requestFirstRecordRunnable", "isCommandBusy: " + isCommandBusy);

        try {
            TimeUnit.MILLISECONDS.sleep(DEVICE_MESSAGE_DELAY); // Pauses for 1 second
        } catch (InterruptedException e) {
            // Handle the exception if the thread is interrupted
            Thread.currentThread().interrupt(); // Restore the interrupted status
            Log.d("requestFirstRecordRunnable", "Thread was interrupted: " + e.getMessage());
        }

        byte[] numRecords = {(byte) (numberOfRecordsStored & 0xFF), (byte) (numberOfRecordsStored >>> 8)};
        byte[] dataToWrite = {GlucoseConstants.OP_CODE_REPORT_STORED_RECORDS, GlucoseConstants.OPERATOR_FIRST_RECORD}; //, 1, numRecords[0], numRecords[1]};
        recordAccessControlPointCharacteristic.setValue(dataToWrite);
        recordAccessControlPointCharacteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        boolean success = gatt.writeCharacteristic(recordAccessControlPointCharacteristic);
        if (!success) {
            Log.e("requestFirstRecordRunnable", "write failed");
            fail();
        }

        requestedFirstRecord = true;

        Log.d("requestFirstRecordRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("requestFirstRecordRunnable", "run finished");
    };

    final Runnable readGlucoseFeatureRunnable = () -> {
        Log.d("readGlucoseFeatureRunnable", "run called");
        Log.d("readGlucoseFeatureRunnable", "Thread: " + Thread.currentThread().getName());
        Log.d("readGlucoseFeatureRunnable", "isCommandBusy: " + isCommandBusy);

        try {
            TimeUnit.MILLISECONDS.sleep(DEVICE_MESSAGE_DELAY); // Pauses for 1 second
        } catch (InterruptedException e) {
            // Handle the exception if the thread is interrupted
            Thread.currentThread().interrupt(); // Restore the interrupted status
            Log.d("readGlucoseFeatureRunnable", "Thread was interrupted: " + e.getMessage());
        }

        if ((glucoseFeatureCharacteristic.getProperties() & BluetoothGattCharacteristic.PROPERTY_READ) != 0) {
            boolean success = gatt.readCharacteristic(glucoseFeatureCharacteristic);
            if (!success) {
                Log.e("readGlucoseFeatureRunnable", "write failed");
                fail();
            }
        } else {
            Log.e("readGlucoseFeatureRunnable", "readGlucoseFeatureRunnable - glucoseFeatureCharacteristic is not readable");
            fail();
        }

        Log.d("readGlucoseFeatureRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("readGlucoseFeatureRunnable", "run finished");
    };

    private void setText() {
        TextView statusText = findViewById(R.id.read_status);
        String status = getStatus();
        statusText.setText(status);
        TextView lastMeasurement = findViewById(R.id.last_measurement);
        lastMeasurement.setText("Last measurement: " + GlucoseMeterReaderApp.lastRecord.getVal());
    }

    private String getStatus() {

        String nl = "\n";
        return "Status: " +
                nl +
                "Number of records found: " + GlucoseMeterReaderApp.numberOfRecordsStored +
                nl +
                "First record: " + GlucoseMeterReaderApp.firstRecord +
                nl +
                "Last record: " + GlucoseMeterReaderApp.lastRecord +
                nl;
    }


    private static float roundFloat(Float value) {
        int decimalPlaces = 2;

        // Convert float to String for exact representation, then to BigDecimal
        BigDecimal bd = new BigDecimal(Float.toString(value));

        // Set the scale (decimal places) and the rounding mode
        bd = bd.setScale(decimalPlaces, RoundingMode.HALF_UP);

        // Get the rounded result back as a float (or use the BigDecimal object)
        return bd.floatValue();
    }

}
