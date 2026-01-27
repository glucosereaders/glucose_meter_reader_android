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
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.util.Log;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ReadDeviceActivity extends Activity {


    private BluetoothDevice device;

    private ConcurrentLinkedQueue<Runnable> commandQueue = new ConcurrentLinkedQueue<>();
    private boolean isCommandBusy = false;

    private BluetoothGatt gatt = null;
    private BluetoothGattCharacteristic glucoseCharacteristic = null;
    private BluetoothGattCharacteristic glucoseMeasurementCharacteristic = null;
    private BluetoothGattCharacteristic glucoseMeasurementContextCharacteristic = null;
    private BluetoothGattCharacteristic recordAccessControlPointCharacteristic = null;
    private int numberOfRecordsStored = 0;
    private boolean readingRecords = false;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d("ReadDeviceActivity", "onCreate called");

        setContentView(R.layout.read_device_activity);

        device = getIntent().getParcelableExtra("selected_device");


    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d("ReadDeviceActivity", "onStart called");
    }


    @Override
    protected void onResume() {
        super.onResume();

        Log.d("ReadDeviceActivity", "onResume called");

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

    }

    private void readCharacteristics() {
        enqueueCommand(connectGattRunnable);
    }




    private void enqueueCommand(Runnable command) {
        Log.d("ReadDeviceActivity", "enqueueCommand");
        Log.d("ReadDeviceActivity", "isCommandBusy: " + isCommandBusy);

        commandQueue.add(command);
        if (!isCommandBusy) {
            nextCommand();
        }
    }

    private void nextCommand() {
        Log.d("ReadDeviceActivity", "nextCommand");
        Log.d("ReadDeviceActivity", "isCommandBusy: " + isCommandBusy);
        if (isCommandBusy) return;

        Runnable command = commandQueue.poll();
        if (command != null) {
            isCommandBusy = true;
            command.run();
        }
    }

    private void resetQueue() {
        commandQueue.clear();
    }


    private void checkDevice(BluetoothDevice device) {

        Log.d("ReadDeviceActivity", "checkDevice called");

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

        // ParcelUuid[] uuids = device.getUuids();


        // BluetoothGatt bluetoothGatt = device.connectGatt(ReadDeviceActivity.this, false, gattCallback);


    }



    private final BroadcastReceiver bondStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.d("ReadDeviceActivity", "onReceive called");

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


    private class CheckCharacteristicsDeviceBluetoothGattCallback extends BluetoothGattCallback {

        private ReadDeviceActivity caller;

        public CheckCharacteristicsDeviceBluetoothGattCallback(ReadDeviceActivity caller) {
            this.caller = caller;
        }

        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onConnectionStateChange called. status = " + status + ", newState = " + newState);
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "device = " + gatt.getDevice().getName());
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                // successfully connected to the GATT Server
                isCommandBusy = false;
                enqueueCommand(discoverServicesRunnable);
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (status == 133) {
                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "GATT error");
                }
                // disconnected from the GATT Server
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "disconnected state: " + newState);
                isCommandBusy = false;
                enqueueCommand(closeGATTRunnable);
            } else {
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "unknown state: " + newState);
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            super.onServicesDiscovered(gatt, status);
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onServicesDiscovered called");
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

                glucoseService.getCharacteristics().forEach(c -> Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "Characteristic: " + c.getUuid().toString()));

                for (BluetoothGattCharacteristic characteristic : glucoseService.getCharacteristics()) {
                    if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_GLUCOSE_FEATURE_CHARACTERISTIC)) {
                        glucoseCharacteristic = characteristic;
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

                if (glucoseCharacteristic == null || glucoseMeasurementCharacteristic == null || glucoseMeasurementContextCharacteristic == null || recordAccessControlPointCharacteristic == null) {
                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "Required characteristic not found");
                } else {
                    isCommandBusy = false;
                    enqueueCommand(indicateRACPRunnable);
                    enqueueCommand(notifyMeasurementRunnable);
                    enqueueCommand(notifyMeasurementContextRunnable);
                    enqueueCommand(requestNumberOfRecordsRunnable);
                    enqueueCommand(requestLastRecordRunnable);
                    enqueueCommand(disconnectGATTRunnable);
                    enqueueCommand(closeGATTRunnable);
                }
            }
        }

        @Override
        public void onDescriptorWrite(BluetoothGatt gatt, BluetoothGattDescriptor descriptor, int status) {
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onDescriptorWrite called");

            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onDescriptorWrite success");
                isCommandBusy = false;
                nextCommand();
            } else {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onDescriptorWrite fail");
            }
        }

        @Override
        public void onCharacteristicWrite(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, int status) {
            super.onCharacteristicWrite(gatt, characteristic, status);

            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicWrite called");

            if (status == BluetoothGatt.GATT_SUCCESS) {
                // Write operation successful
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicWrite - Write success");
                // You can now proceed with the next GATT operation if needed (e.g., send the next chunk of data)
                //isCommandBusy = false;
                //nextCommand();
            } else {
                // Write operation failed, handle the error based on the status code
                Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicWrite - Write success");
            }
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic) {
            super.onCharacteristicChanged(gatt, characteristic);
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged called");

            if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_RECORD_ACCESS_CONTROL_POINT_CHARACTERISTIC)) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID");
                byte[] values = characteristic.getValue();
                if (values[0] == GlucoseConstants.OP_CODE_NUMBER_OF_STORED_RECORDS_RESPONSE && values[1] == 0) {
                    numberOfRecordsStored = values[2] + (values[3] << 8);
                    Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - records: " + numberOfRecordsStored);
                    isCommandBusy = false;
                    nextCommand();
                    return;
                } else if (values[0] == GlucoseConstants.OP_CODE_REQUEST_RESPONSE_CODE && values[1] == 0) {
                    // Read all records success
                    if (readingRecords && values[2] == 1 && values[3] == 1) {
                        Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - read all records: success");
                        readingRecords = false;
                        isCommandBusy = false;
                        nextCommand();
                    } else {
                        Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - error: " + Arrays.toString(characteristic.getValue()));                        resetQueue();
                        isCommandBusy = false;
                        enqueueCommand(closeGATTRunnable);
                    }
                    return;
                } else {
                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - RecordAccessControlPointCharacteristicUUID - error: " + Arrays.toString(characteristic.getValue()));
                    resetQueue();
                    isCommandBusy = false;
                    enqueueCommand(closeGATTRunnable);
                    return;
                }
            } else if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_GLUCOSE_MEASUREMENT_CHARACTERISTIC)) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - GlucoseMeasurementCharacteristicUUID");
                if (readingRecords) {
                    parseRecord(characteristic.getValue());
                    return;
                } else {
                    Log.e("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - GlucoseMeasurementCharacteristicUUID - error: " + Arrays.toString(characteristic.getValue()));
                }
            } else if (characteristic.getUuid().toString().equals(GlucoseConstants.UUID_GLUCOSE_MEASUREMENT_CONTEXT_CHARACTERISTIC)) {
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged - GlucoseMeasurementContextCharacteristicUUID");
                Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged: value = " + Arrays.toString(characteristic.getValue()));
                return;
            }

            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged called");
            Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "onCharacteristicChanged: value = " + Arrays.toString(characteristic.getValue()));
            isCommandBusy = false;
            nextCommand();
        }
    }

    private void parseRecord(byte[] data) {
        int flags = data[0] & 0xFF;
        boolean timeOffsetFieldPresent = (flags & 1) == 1;
        int seqNo = (data[1] & 0xFF) | ((data[2] & 0xFF) << 8);
        int year = (data[3] & 0xFF) | ((data[4]  & 0xFF) << 8);
        int month = data[5] & 0xFF;
        int day = data[6] & 0xFF;
        int hour = data[7] & 0xFF;
        int minute = data[8] & 0xFF;
        int second = data[9] & 0xFF;

        LocalDateTime timestamp = LocalDateTime.of(year, month, day, hour, minute, second);

        if (timeOffsetFieldPresent)
        {
            var timeOffset = (data[10] & 0xFF) | ((data[11] & 0xFF) << 8);
            timestamp = timestamp.plusMinutes(timeOffset);
        }

        float glucoseConcentration = timeOffsetFieldPresent ? convertMedFloat16(data[13], data[12]) : convertMedFloat16(data[11], data[10]);

        Log.d("CheckCharacteristicsDeviceBluetoothGattCallback", "flags: " + flags + ", timeOffsetFieldPresent: " + timeOffsetFieldPresent + ", seqNo: " + seqNo + ", date/time: " + timestamp.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + ", value: " + glucoseConcentration);
    }

    private static float convertMedFloat16(byte hi, byte lo) {
        // Get exponent from hi byte - first 4 bits, handling sign in conversion
        int exp = (hi & 0xFF) >>> 4;
        if ((exp & 0x8) != 0) {
            exp = -((exp ^ 0xF) + 1);
        }

        // Get mantissa from lo + hi 4 bits
        int mantissa = (lo & 0xFF) | ((hi & 0x0F) << 8);

        // Convert to float, adjusting exponent, assumes value is in mol/L - converting to mmol/L
        return (float)(mantissa * Math.pow(10, exp + 3));
    }


    Runnable connectGattRunnable = () -> {
        Log.d("connectGattRunnable", "run called");
        Log.d("connectGattRunnable", "isCommandBusy: " + isCommandBusy);

        gatt = device.connectGatt(null, false, new CheckCharacteristicsDeviceBluetoothGattCallback(null));
        Log.d("connectGattRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("connectGattRunnable", "run finished");
    };

    Runnable discoverServicesRunnable = () -> {
        Log.d("discoverServicesRunnable", "run called");
        Log.d("discoverServicesRunnable", "isCommandBusy: " + isCommandBusy);
        boolean discoverServices = gatt.discoverServices();
        Log.d("discoverServicesRunnable", "Device: " + gatt.getDevice().getName() + " - Services discovered: " + discoverServices);
        Log.d("discoverServicesRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("discoverServicesRunnable", "run finished");
    };

    Runnable disconnectGATTRunnable = () -> {
        Log.d("disconnectAndCloseGATTRunnable", "run called");
        Log.d("disconnectAndCloseGATTRunnable", "isCommandBusy: " + isCommandBusy);
        gatt.disconnect();
        Log.d("disconnectAndCloseGATTRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("disconnectAndCloseGATTRunnable", "run finished");
    };

    Runnable closeGATTRunnable = () -> {
        Log.d("closeGATTRunnable", "run called");
        Log.d("closeGATTRunnable", "isCommandBusy: " + isCommandBusy);
        gatt.close();
        Log.d("closeGATTRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("closeGATTRunnable", "run finished");
    };

    Runnable indicateRACPRunnable = () -> {
        Log.d("indicateRACPRunnable", "run called");
        Log.d("indicateRACPRunnable", "isCommandBusy: " + isCommandBusy);
        gatt.setCharacteristicNotification(recordAccessControlPointCharacteristic, true);
        BluetoothGattDescriptor descriptor = recordAccessControlPointCharacteristic.getDescriptors().get(0);
        descriptor.setValue(BluetoothGattDescriptor.ENABLE_INDICATION_VALUE);
        gatt.writeDescriptor(descriptor);
        Log.d("indicateRACPRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("indicateRACPRunnable", "run finished");
    };


    Runnable notifyMeasurementRunnable = () -> {
        Log.d("notifyMeasurementRunnable", "run called");
        Log.d("notifyMeasurementRunnable", "isCommandBusy: " + isCommandBusy);
        gatt.setCharacteristicNotification(glucoseMeasurementCharacteristic, true);
        BluetoothGattDescriptor descriptor = glucoseMeasurementCharacteristic.getDescriptors().get(0);
        descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
        gatt.writeDescriptor(descriptor);
        Log.d("notifyMeasurementRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("notifyMeasurementRunnable", "run finished");
    };

    Runnable notifyMeasurementContextRunnable = () -> {
        Log.d("notifyMeasurementContextRunnable", "run called");
        Log.d("notifyMeasurementContextRunnable", "isCommandBusy: " + isCommandBusy);        gatt.setCharacteristicNotification(glucoseMeasurementContextCharacteristic, true);
        BluetoothGattDescriptor descriptor = glucoseMeasurementContextCharacteristic.getDescriptors().get(0);
        descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
        gatt.writeDescriptor(descriptor);
        Log.d("notifyMeasurementContextRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("notifyMeasurementContextRunnable", "run finished");
    };


    Runnable requestNumberOfRecordsRunnable = () -> {
        Log.d("requestNumberOfRecordsRunnable", "run called");
        Log.d("requestNumberOfRecordsRunnable", "isCommandBusy: " + isCommandBusy);
        byte[] dataToWrite = {4, 1};
        recordAccessControlPointCharacteristic.setValue(dataToWrite);
        recordAccessControlPointCharacteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        boolean success = gatt.writeCharacteristic(recordAccessControlPointCharacteristic);
        if (!success) {
            Log.e("requestNumberOfRecordsRunnable", "write failed");
        }
        Log.d("requestNumberOfRecordsRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("requestNumberOfRecordsRunnable", "run finished");
    };

    Runnable requestAllRecordsRunnable = () -> {
        Log.d("requestAllRecordsRunnable", "run called");
        Log.d("requestAllRecordsRunnable", "isCommandBusy: " + isCommandBusy);
        byte[] dataToWrite = {1, 1};
        recordAccessControlPointCharacteristic.setValue(dataToWrite);
        recordAccessControlPointCharacteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        boolean success = gatt.writeCharacteristic(recordAccessControlPointCharacteristic);
        if (!success) {
            Log.e("requestAllRecordsRunnable", "write failed");
            readingRecords = false;
            resetQueue();
            isCommandBusy = false;
            enqueueCommand(closeGATTRunnable);
        } else {
            readingRecords = true;
        }
        Log.d("requestAllRecordsRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("requestAllRecordsRunnable", "run finished");
    };

    Runnable requestLastRecordRunnable = () -> {
        Log.d("requestLastRecordRunnable", "run called");
        Log.d("requestLastRecordRunnable", "isCommandBusy: " + isCommandBusy);
        byte[] numRecords = {(byte) (numberOfRecordsStored & 0xFF), (byte) (numberOfRecordsStored >>> 8)};
        byte[] dataToWrite = {GlucoseConstants.OP_CODE_REPORT_STORED_RECORDS, GlucoseConstants.OPERATOR_LAST_RECORD}; //, 1, numRecords[0], numRecords[1]};
        recordAccessControlPointCharacteristic.setValue(dataToWrite);
        recordAccessControlPointCharacteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        boolean success = gatt.writeCharacteristic(recordAccessControlPointCharacteristic);
        if (!success) {
            Log.e("requestLastRecordRunnable", "write failed");
            readingRecords = false;
            resetQueue();
            isCommandBusy = false;
            enqueueCommand(closeGATTRunnable);
        } else {
            readingRecords = true;
        }
        Log.d("requestLastRecordRunnable", "isCommandBusy: " + isCommandBusy);
        Log.d("requestLastRecordRunnable", "run finished");
    };

}
