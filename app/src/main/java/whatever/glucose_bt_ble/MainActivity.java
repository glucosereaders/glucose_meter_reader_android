package whatever.glucose_bt_ble;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.StrictMode;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;


import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class MainActivity extends Activity {

    private static final int REQUEST_ENABLE_BT = 1;
    private static final int REQUEST_ACCESS_FINE_LOCATION = 2;
    public static final int REQUEST_ENABLE_LOCATION = 3;

    private static final String MEASUREMENTS_FILENAME = "measurements.json";
    private static BluetoothAdapter bluetoothAdapter;
    private static BluetoothLeScanner bluetoothLeScanner;

    private static boolean runWithBluetooth = false;

    private boolean hasBluetoothLeFeature;
    private boolean isBluetoothManagerAvailable;
    private boolean isBluetoothAdaptorAvailable;
    private boolean isBluetoothAdaptorEnabled;
    private boolean isLocationEnabled;
    private boolean isBluetoothLeScannerAvailable;

    protected boolean canScanDevices = false;
    protected static boolean hasExistingMeasurements = false;

    protected static BluetoothLeScanner getBluetoothLeScanner() {
        return bluetoothLeScanner;
    }

    protected static BluetoothAdapter getBluetoothAdapter() {
        return bluetoothAdapter;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d("MainActivity", "onCreate called");

        StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder(StrictMode.getVmPolicy())
                .detectLeakedClosableObjects()
                .penaltyLog()
                .build());

        setContentView(R.layout.startup);

        initAndCheck();

        setupStartButton();
    }

    private void initAndCheck() {
        Log.d("MainActivity", "initAndCheck called");
        hasBluetoothLeFeature = hasBluetoothLeFeature();
        isBluetoothManagerAvailable = isBluetoothManagerAvailable();
        isBluetoothAdaptorAvailable = isBluetoothAdaptorAvailable();
        isBluetoothAdaptorEnabled = isBluetoothAdaptorEnabled();
        isBluetoothLeScannerAvailable = isBluetoothLeScannerAvailable();
        isLocationEnabled = isLocationEnabled();
        hasExistingMeasurements = hasExistingMeasurements();
        runWithBluetooth = hasBluetoothLeFeature && isBluetoothManagerAvailable && isBluetoothAdaptorAvailable;
    }


    @Override
    protected void onStart() {
        super.onStart();
        Log.d("MainActivity", "onStart called");
    }


    @Override
    protected void onResume() {
        super.onResume();
        Log.d("MainActivity", "onResume called");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d("MainActivity", "onPause called");
    }


    @Override
    protected void onStop() {
        super.onStop();
        Log.d("MainActivity", "onStop called");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d("MainActivity", "onRestart called");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d("MainActivity", "onDestroy called");
    }


    private void setupStartButton() {
        Log.d("MainActivity", "setupStartButton called");

        Button start_button = findViewById(R.id.start_button);

        start_button.setOnClickListener(v -> {

            if (runWithBluetooth) {
                checkPermissions();
            } else {
                setupMain();
            }
        });
    }

    private void setupReadButton() {
        Log.d("MainActivity", "setupReadButton called");

        Button read_button = findViewById(R.id.read_button);

        read_button.setOnClickListener(v -> {
            Toast.makeText(MainActivity.this, "Read button was pressed!", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(MainActivity.this, ExistingMeasurementsActivity.class);
            startActivity(intent);
        });
    }


    private boolean isBluetoothAdaptorAvailable() {
        Log.d("MainActivity", "isBluetoothAdaptorAvailable called");

        final BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        if (bluetoothManager == null) {
            Log.d("MainActivity", "BluetoothManager not available");
            return false;
        }

        bluetoothAdapter = bluetoothManager.getAdapter();

        if (bluetoothAdapter == null) {
            Log.d("MainActivity", "BluetoothAdapter not available");
            return false;
        }

        Log.d("MainActivity", "BluetoothAdapter available");

        return true;
    }

    private boolean hasBluetoothLeFeature() {
        Log.d("MainActivity", "hasBluetoothLeFeature called");

        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)) {
            Log.d("MainActivity", "Bleutooth LE feature not available");
            return false;
        }
        Log.d("MainActivity", "Bleutooth LE feature available");
        return true;
    }

    private boolean isBluetoothManagerAvailable() {
        Log.d("MainActivity", "isBluetoothManagerAvailable called");

        final BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        if (bluetoothManager == null) {
            Log.d("MainActivity", "BluetoothManager not available");
            return false;
        }
        Log.d("MainActivity", "BluetoothManager available");
        return true;
    }

    private boolean isBluetoothAdaptorEnabled() {
        Log.d("MainActivity", "isBluetoothAdaptorEnabled called");

        if (bluetoothAdapter == null) {
            Log.d("MainActivity", "BluetoothAdapter not available");
            return false;
        }

        Log.d("MainActivity", "BluetoothAdapter " + (bluetoothAdapter.isEnabled() ? "" : "not ") + "enabled");

        return bluetoothAdapter.isEnabled();
    }

    private void requestEnableBluetooth() {
        Intent intent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
        startActivityForResult(intent, REQUEST_ENABLE_BT);
    }

    private void requestEnableLocation() {
        Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        startActivityForResult(intent, REQUEST_ENABLE_LOCATION);
    }

    private boolean isBluetoothLeScannerAvailable() {
        Log.d("MainActivity", "isBluetoothLeScannerAvailable called");

        bluetoothLeScanner = bluetoothAdapter.getBluetoothLeScanner();

        if (bluetoothLeScanner == null) {
            Log.d("MainActivity", "Bluetooth LE scanner not available");
            return false;
        }
        Log.d("MainActivity", "Bluetooth LE scanner available");
        return true;
    }

    private void checkPermissions() {
        Log.d("MainActivity", "checkPermissions called");

        if (!isBluetoothAdaptorEnabled) {
            // request bluetooth turned on
            Log.d("MainActivity", "Bluetooth not turned on");
            requestEnableBluetooth();
            return;
        }

        if (!isLocationEnabled) {
            // request location turned on
            Log.d("MainActivity", "Location is not turned on");
            requestEnableLocation();
            return;
        }

        if (!hasAccessFineLocationPermission()) {
            requestFineLocationPermission();
        } else {
            Log.d("MainActivity", "Bluetooth permissions granted");
            canScanDevices = true;
            setupMain();
        }
    }

    private void requestFineLocationPermission() {
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_ACCESS_FINE_LOCATION);
    }


    private boolean hasAccessFineLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        Log.d("MainActivity", "onActivityResult called");

        if (requestCode == REQUEST_ENABLE_BT) {
            if (resultCode == Activity.RESULT_OK) {
                Log.d("MainActivity", "Enable Bluetooth result: OK");
                isBluetoothAdaptorEnabled = isBluetoothAdaptorEnabled();
                isBluetoothLeScannerAvailable = isBluetoothLeScannerAvailable();
                checkPermissions();
            } else if (resultCode == Activity.RESULT_CANCELED) {
                Log.d("MainActivity", "Enable Bluetooth result: Cancel");
                canScanDevices = false;
                setupMain();
            } else {
                // TODO: finish() ?
                Log.e("MainActivity", "Enable Bluetooth result: " + resultCode);
            }
        } else if (requestCode == REQUEST_ENABLE_LOCATION) {
            Log.d("MainActivity", "Enable request location returned. Location enabled: " + isLocationEnabled());
            isLocationEnabled = isLocationEnabled();
            if (isLocationEnabled) {
                Log.d("MainActivity", "Enable Location result: OK");
                checkPermissions();
            } else {
                Log.d("MainActivity", "Enable Location result: Cancel");
                canScanDevices = false;
                setupMain();
            }

        } else {
            Log.e("MainActivity", "Unknown request code received: " + requestCode);
            finish();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        Log.d("MainActivity", "onRequestPermissionsResult called");

        if (requestCode == REQUEST_ACCESS_FINE_LOCATION) {

            if (permissions.length != 1) {
                Log.e("MainActivity", "Unexpected # of permissions: " + permissions.length);
                Toast.makeText(this, "Unexpected # of permissions: " + permissions.length, Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            if (!permissions[0].equals(Manifest.permission.ACCESS_FINE_LOCATION)) {
                Log.e("MainActivity", "Unexpected permission: " + permissions[0]);
                Toast.makeText(this, "Unexpected permission: " + permissions[0], Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            if (grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Log.d("MainActivity", "No permission to use BLE");
                canScanDevices = false;
            } else {
                Log.d("MainActivity", "Permission granted to use BLE");
                canScanDevices = true;
            }

            setupMain();

        } else {
            Log.e("MainActivity", "Unexpected request code: " + requestCode);
            Toast.makeText(this, "Unexpected request code: " + requestCode, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void setupMain() {
        setContentView(R.layout.activity_main);
        if (canScanDevices) {
            setupScanButton();
        } else {
            disableScanButton();
        }
        if (hasExistingMeasurements) {
            setupReadButton();
        } else {
            disableReadButton();
        }

        TextView statusText = findViewById(R.id.status_text);
        String status = getStatus();
        statusText.setText(status);


    }


    private String getStatus() {
        String newline = "\n";
        StringBuilder statusStringBuilder = new StringBuilder();
        statusStringBuilder.append("Can read BLE devices: ");
        statusStringBuilder.append(canScanDevices);
        statusStringBuilder.append(newline);
        if (!canScanDevices) {
            statusStringBuilder.append("Bluetooth LE feature supported: ");
            statusStringBuilder.append(hasBluetoothLeFeature);
            statusStringBuilder.append(newline);
            statusStringBuilder.append("Bluetooth Manager available: ");
            statusStringBuilder.append(isBluetoothManagerAvailable);
            statusStringBuilder.append(newline);
            statusStringBuilder.append("Bluetooth Adaptor available: ");
            statusStringBuilder.append(isBluetoothAdaptorAvailable);
            statusStringBuilder.append(newline);
            statusStringBuilder.append("Bluetooth Adaptor enabled: ");
            statusStringBuilder.append(isBluetoothAdaptorEnabled);
            statusStringBuilder.append(newline);
            statusStringBuilder.append("Location service enabled: ");
            statusStringBuilder.append(isLocationEnabled);
            statusStringBuilder.append(newline);
            statusStringBuilder.append("Bluetooth LE permissions allowed: ");
            statusStringBuilder.append(hasAccessFineLocationPermission());
            statusStringBuilder.append(newline);
        }

        statusStringBuilder.append("Has existing, stored measurements: ");
        statusStringBuilder.append(hasExistingMeasurements);

        return statusStringBuilder.toString();
    }

    private void disableReadButton() {
        Button read_button = findViewById(R.id.read_button);
        if (read_button != null) {
            read_button.setVisibility(View.GONE);
        }
    }

    private void disableScanButton() {
        Button scan_button = findViewById(R.id.scan_button);
        if (scan_button != null) {
            scan_button.setVisibility(View.GONE);
        }
    }

    private void setupScanButton() {
        Button scan_button = findViewById(R.id.scan_button);

        scan_button.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ScanningActivity.class);
            startActivity(intent);
        });
    }


    private boolean hasExistingMeasurements() {

        Log.d("MainActivity", "hasExistingMeasurements called");

        Path path = Paths.get(this.getFilesDir() + "/" + MEASUREMENTS_FILENAME);

        if (!Files.exists(path) || !Files.isReadable(path) || !Files.isWritable(path) || !Files.isRegularFile(path)) {
            Log.d("MainActivity", "Existing measurements not found. File not present or available: " + path.toString());
            return false;
        }

        try (Reader reader = Files.newBufferedReader(path)) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            GMDeviceMeasurements measurements = gson.fromJson(reader, GMDeviceMeasurements.class);
            if (measurements == null || measurements.getDeviceList() == null || measurements.getDeviceList().size() == 0) {
                return false;
            }
            Log.d("MainActivity", "Existing measurements found. Read devices: " + measurements.getDeviceList().size());
        } catch (IOException e) {
            Log.e("MainActivity", "Failed to read from file", e);
            return false;
        }

        return true;
    }

    private boolean isLocationEnabled() {
        Log.d("MainActivity", "isLocationEnabled called");

        LocationManager locationManager = (LocationManager) this.getSystemService(Context.LOCATION_SERVICE);
        boolean gps_enabled = false;
        boolean network_enabled = false;

        try {
            gps_enabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (Exception ex) {
        }

        try {
            network_enabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Exception ex) {
        }

        boolean enabled = gps_enabled || network_enabled;

        Log.d("MainActivity", "Location " + (enabled ? "" : "not ") + "enabled");

        return enabled;
    }

}
