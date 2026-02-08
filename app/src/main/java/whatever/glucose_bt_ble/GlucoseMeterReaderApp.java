package whatever.glucose_bt_ble;

import android.app.Application;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.location.LocationManager;
import android.os.StrictMode;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class GlucoseMeterReaderApp extends Application {

    private static BluetoothAdapter bluetoothAdapter = null;
    private static BluetoothLeScanner bluetoothLeScanner = null;

    private static GMDeviceMeasurements measurements = null;

    static final String MEASUREMENTS_FILENAME = "measurements.json";

    static boolean runWithBluetooth = false;

    static boolean hasBluetoothLeFeature;
    static boolean isBluetoothManagerAvailable;
    static boolean isBluetoothAdaptorAvailable;
    static boolean isBluetoothAdaptorEnabled;
    static boolean isLocationEnabled;

    static boolean canScanDevices = false;
    static boolean hasExistingMeasurements = false;
    static boolean isBluetoothLeScannerAvailable;



    private static GMDevice selectedDevice = null;
    protected static int numberOfRecordsStored = 0;
    protected static GMMeasurement firstRecord = null;
    protected static GMMeasurement lastRecord = null;
    protected static List<GMMeasurement> allRecords = new ArrayList<>();


    static final Gson gson = new GsonBuilder().setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, (JsonDeserializer<LocalDateTime>) (json, type, jsonDeserializationContext) ->
                    LocalDateTime.parse(json.getAsString(), DateTimeFormatter.ISO_LOCAL_DATE_TIME))
            .registerTypeAdapter(LocalDateTime.class, (JsonSerializer<LocalDateTime>) (localDateTime, type, jsonSerializationContext ) ->
                    new JsonPrimitive(localDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
            .create();


    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("GlucoseMeterReaderApp", "onCreate called");

        ProcessLifecycleOwner.get().getLifecycle().addObserver(new AppLifecycleObserver());

        initAndCheck();


    }

    private void initAndCheck() {
//        Log.d("MainActivity", "initAndCheck called");
        hasBluetoothLeFeature = hasBluetoothLeFeature();
        isBluetoothManagerAvailable = isBluetoothManagerAvailable();
        isBluetoothAdaptorAvailable = isBluetoothAdaptorAvailable();
        isBluetoothAdaptorEnabled = isBluetoothAdaptorEnabled();
        isBluetoothLeScannerAvailable = isBluetoothLeScannerAvailable();
        isLocationEnabled = isLocationEnabled(getApplicationContext());
        hasExistingMeasurements = hasExistingMeasurements(this);
        runWithBluetooth = hasBluetoothLeFeature && isBluetoothManagerAvailable && isBluetoothAdaptorAvailable;
    }



    private boolean isBluetoothAdaptorAvailable() {
        //Log.d("MainActivity", "isBluetoothAdaptorAvailable called");

        final BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);

        if (bluetoothManager == null) {
            Log.d("GlucoseMeterReaderApp", "BluetoothManager not available");
            return false;
        }

        GlucoseMeterReaderApp.setBluetoothAdapter(bluetoothManager.getAdapter());

        if (GlucoseMeterReaderApp.getBluetoothAdapter() == null) {
            Log.d("GlucoseMeterReaderApp", "BluetoothAdapter not available");
            return false;
        }

        Log.d("GlucoseMeterReaderApp", "BluetoothAdapter available");
        return true;
    }

    private boolean hasBluetoothLeFeature() {
        //Log.d("MainActivity", "hasBluetoothLeFeature called");

        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)) {
            Log.d("GlucoseMeterReaderApp", "Bluetooth LE feature not available");
            return false;
        }

        Log.d("GlucoseMeterReaderApp", "Bluetooth LE feature available");
        return true;
    }

    private boolean isBluetoothManagerAvailable() {
        //Log.d("MainActivity", "isBluetoothManagerAvailable called");

        final BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);

        if (bluetoothManager == null) {
            Log.d("GlucoseMeterReaderApp", "BluetoothManager not available");
            return false;
        }

        Log.d("GlucoseMeterReaderApp", "BluetoothManager available");
        return true;
    }



    static boolean isBluetoothAdaptorEnabled() {
        //Log.d("MainActivity", "isBluetoothAdaptorEnabled called");

        if (GlucoseMeterReaderApp.getBluetoothAdapter() == null) {
            Log.d("GlucoseMeterReaderApp", "BluetoothAdapter not available");
            return false;
        }

        Log.d("GlucoseMeterReaderApp", "BluetoothAdapter " + (GlucoseMeterReaderApp.getBluetoothAdapter().isEnabled() ? "" : "not ") + "enabled");
        return GlucoseMeterReaderApp.getBluetoothAdapter().isEnabled();
    }

    static boolean isBluetoothLeScannerAvailable() {
        //Log.d("MainActivity", "isBluetoothLeScannerAvailable called");

        GlucoseMeterReaderApp.setBluetoothLeScanner(GlucoseMeterReaderApp.getBluetoothAdapter().getBluetoothLeScanner());

        if (GlucoseMeterReaderApp.getBluetoothLeScanner() == null) {
            Log.d("GlucoseMeterReaderApp", "Bluetooth LE scanner not available");
            return false;
        }

        Log.d("GlucoseMeterReaderApp", "Bluetooth LE scanner available");
        return true;
    }


    static boolean isLocationEnabled(Context ctx) {
        //Log.d("MainActivity", "isLocationEnabled called");

        LocationManager locationManager = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        boolean gps_enabled = false;
        boolean network_enabled = false;

        try {
            gps_enabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (Exception ignored) {
        }

        try {
            network_enabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Exception ignored) {
        }

        boolean enabled = gps_enabled || network_enabled;

        Log.d("GlucoseMeterReaderApp", "Location " + (enabled ? "" : "not ") + "enabled");

        return enabled;
    }



    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Log.d("GlucoseMeterReaderApp", "onConfigurationChanged called");
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        Log.d("GlucoseMeterReaderApp", "onLowMemory called");
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        Log.d("GlucoseMeterReaderApp", "onTerminate called");
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        Log.d("GlucoseMeterReaderApp", "onTrimMemory called");
    }

    static void setBluetoothAdapter(BluetoothAdapter adapter) {
        bluetoothAdapter = adapter;
    }

    static void setBluetoothLeScanner(BluetoothLeScanner scanner) {
        bluetoothLeScanner = scanner;
    }

    static BluetoothAdapter getBluetoothAdapter() {
        return bluetoothAdapter;
    }

    static BluetoothLeScanner getBluetoothLeScanner() {
        return bluetoothLeScanner;
    }

    static GMDeviceMeasurements getStoredMeasurements(Context ctx) {

        Path path = Paths.get(ctx.getFilesDir() + "/" + GlucoseMeterReaderApp.MEASUREMENTS_FILENAME);

        try (Reader reader = Files.newBufferedReader(path)) {

            return gson.fromJson(reader, GMDeviceMeasurements.class);

        } catch (IOException e) {
            // TODO: handle exception robustly
            Log.e("GlucoseMeterReaderApp", "Failed to read from file", e);
            return null;
        }
    }


    static boolean hasExistingMeasurementsFile(Context ctx) {
        Log.d("GlucoseMeterReaderApp", "hasExistingMeasurementsFile called");

        Path path = Paths.get(ctx.getFilesDir() + "/" + GlucoseMeterReaderApp.MEASUREMENTS_FILENAME);

        if (!Files.exists(path) || !Files.isReadable(path) || !Files.isWritable(path) || !Files.isRegularFile(path)) {
            Log.d("GlucoseMeterReaderApp", "Existing measurements not found. File not present or available: " + path.toString());
            return false;
        }
        return true;
    }

    static boolean hasExistingMeasurements(Context ctx) {

        Log.d("GlucoseMeterReaderApp", "hasExistingMeasurements called");

        if (!hasExistingMeasurementsFile(ctx)) {
            return false;
        }

        Path path = Paths.get(ctx.getFilesDir() + "/" + GlucoseMeterReaderApp.MEASUREMENTS_FILENAME);

        try (Reader reader = Files.newBufferedReader(path)) {

            GMDeviceMeasurements measurements = gson.fromJson(reader, GMDeviceMeasurements.class);

            if (measurements == null || measurements.getDeviceList() == null || measurements.getDeviceList().isEmpty()) {
                return false;
            }

            reader.close();

        } catch (IOException e) {
            // TODO: handle exception robustly
            Log.e("GlucoseMeterReaderApp", "Failed to read from file", e);
            return false;
        }

        Log.d("GlucoseMeterReaderApp", "Existing measurements found");

        return true;
    }

    static boolean hasExistingMeasurements(Context ctx, String deviceAddress) {

        Log.d("GlucoseMeterReaderApp", "hasExistingMeasurements called");

        if (!hasExistingMeasurementsFile(ctx)) {
            return false;
        }

        if (!hasExistingMeasurements(ctx)) {
            return false;
        }

        Path path = Paths.get(ctx.getFilesDir() + "/" + GlucoseMeterReaderApp.MEASUREMENTS_FILENAME);

        try (Reader reader = Files.newBufferedReader(path)) {

            GMDeviceMeasurements measurements = gson.fromJson(reader, GMDeviceMeasurements.class);
            return measurements.getDeviceList()
                    .stream()
                    .anyMatch(d -> d.getAddress().equals(deviceAddress));

        } catch (IOException e) {
            // TODO: handle exception robustly
            Log.e("GlucoseMeterReaderApp", "Failed to read from file", e);
            return false;
        }
    }



    private static class AppLifecycleObserver implements DefaultLifecycleObserver {
        @Override
        public void onCreate(@NonNull LifecycleOwner owner) {
            DefaultLifecycleObserver.super.onStart(owner);
            Log.d("AppLifecycleObserver", "onCreate called");

            StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder(StrictMode.getVmPolicy())
                    .detectLeakedClosableObjects()
                    .penaltyLog() // This will print a more detailed stack trace to Logcat
                    .build());

        }

        @Override
        public void onStart(@NonNull LifecycleOwner owner) {
            DefaultLifecycleObserver.super.onStart(owner);
            Log.d("AppLifecycleObserver", "onStart called");
        }

        @Override
        public void onResume(@NonNull LifecycleOwner owner) {
            DefaultLifecycleObserver.super.onResume(owner);
            Log.d("AppLifecycleObserver", "onResume called");
        }

        @Override
        public void onPause(@NonNull LifecycleOwner owner) {
            DefaultLifecycleObserver.super.onPause(owner);
            Log.d("AppLifecycleObserver", "onPause called");
        }

        @Override
        public void onStop(@NonNull LifecycleOwner owner) {
            DefaultLifecycleObserver.super.onStop(owner);
            Log.d("AppLifecycleObserver", "onStop called");
        }

        @Override
        public void onDestroy(@NonNull LifecycleOwner owner) {
            DefaultLifecycleObserver.super.onDestroy(owner);
            Log.d("AppLifecycleObserver", "onDestroy called");
        }
    }
}
