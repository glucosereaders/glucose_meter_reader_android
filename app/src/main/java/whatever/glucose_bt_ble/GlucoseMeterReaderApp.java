package whatever.glucose_bt_ble;

import android.app.Application;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.le.BluetoothLeScanner;
import android.content.res.Configuration;
import android.util.Log;

public class GlucoseMeterReaderApp extends Application {

    private static BluetoothAdapter bluetoothAdapter = null;
    private static BluetoothLeScanner bluetoothLeScanner = null;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("GlucoseMeterReaderApp", "onCreate called");
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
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

    public static void setBluetoothAdapter(BluetoothAdapter adapter) {
        bluetoothAdapter = adapter;
    }

    public static void setBluetoothLeScanner(BluetoothLeScanner scanner) {
        bluetoothLeScanner = scanner;
    }

    public static BluetoothAdapter getBluetoothAdapter() {
        return bluetoothAdapter;
    }

    public static BluetoothLeScanner getBluetoothLeScanner() {
        return bluetoothLeScanner;
    }
}
