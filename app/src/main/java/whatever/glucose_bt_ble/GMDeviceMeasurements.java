package whatever.glucose_bt_ble;

import java.util.ArrayList;
import java.util.List;

class GMDeviceMeasurements {

    private final List<GMDevice> deviceList = new ArrayList<>();

    GMDeviceMeasurements() {
    }

    GMDeviceMeasurements(List<GMDevice> deviceList) {
        setDeviceList(deviceList);
    }

    List<GMDevice> getDeviceList() {
        return deviceList;
    }

    void setDeviceList(List<GMDevice> deviceList) {
        this.deviceList.clear();
        this.deviceList.addAll(deviceList);
    }
}
