package whatever.glucose_bt_ble;

import android.bluetooth.BluetoothDevice;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStore;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class ViewAllRecordsActivity extends FragmentActivity {


    private DeviceRecordsViewModel model = null;
    private ViewModelStore viewModelStore;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d("ViewAllRecordsActivity", "onCreate called");

        setContentView(R.layout.view_all_records);

        TabLayout tabLayout = findViewById(R.id.tab_layout);
        ViewPager2 viewPager = findViewById(R.id.view_pager);

        TabPageAdapter pagerAdapter = new TabPageAdapter(this);
        viewPager.setAdapter(pagerAdapter);

        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> {
                    switch (position) {
                        case 0:
                            tab.setText("Table");
                            break;
                        case 1:
                            tab.setText("Graph");
                            break;
                    }
                }).attach();

        viewPager.setUserInputEnabled(false);

        model = new ViewModelProvider(this).get(DeviceRecordsViewModel.class);

    }

    @Override
    protected void onResume() {
        super.onResume();

        Log.d("ViewAllRecordsActivity", "onResume called");

        String deviceName = getIntent().getStringExtra("selected_device_name");

        TextView deviceNameTextView = findViewById(R.id.selected_device_name);
        deviceNameTextView.setText(deviceName);

        model.setDeviceRecords(GlucoseMeterReaderApp.allRecords);

    }

    @NonNull
    @Override
    public ViewModelStore getViewModelStore() {
        if (viewModelStore == null) {
            viewModelStore = new ViewModelStore();
        }
        return viewModelStore;
    }


}


