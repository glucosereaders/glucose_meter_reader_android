package whatever.glucose_bt_ble;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Comparator;
import java.util.List;

public class DeviceRecordsViewModel extends ViewModel {

    private final MutableLiveData<List<GMMeasurement>> deviceRecords = new MutableLiveData<>();

    public LiveData<List<GMMeasurement>> getDeviceRecords() {
        return deviceRecords;
    }

    public void setDeviceRecords(List<GMMeasurement> records) {
        Log.d("DeviceRecordsViewModel", "setDeviceRecords called");
        records.sort(Comparator.comparing(GMMeasurement::getTs));
        deviceRecords.postValue(records);
    }

}
