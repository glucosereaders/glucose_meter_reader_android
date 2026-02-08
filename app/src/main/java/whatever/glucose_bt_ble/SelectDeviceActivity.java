package whatever.glucose_bt_ble;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SelectDeviceActivity extends Activity {

    private SelectDeviceListAdapter adapter;

    // private final List<SelectDeviceListAdapter.Device> deviceList = Collections.synchronizedList(new ArrayList<>());



    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d("SelectDeviceActivity", "onCreate called");

        setContentView(R.layout.select_device);

        RecyclerView recyclerView = findViewById(R.id.select_device_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SelectDeviceListAdapter();
        recyclerView.setAdapter(adapter);

    }

    @Override
    protected void onResume() {
        super.onResume();

        Log.d("SelectDeviceActivity", "onResume called");

        // adapter.clear();

        initDeviceList();

    }

    private void initDeviceList() {
        GMDeviceMeasurements measurements = GlucoseMeterReaderApp.getStoredMeasurements(this);
        measurements.getDeviceList().forEach(d -> adapter.addDevice(d.getAddress(), d.getName()));
    }
}
