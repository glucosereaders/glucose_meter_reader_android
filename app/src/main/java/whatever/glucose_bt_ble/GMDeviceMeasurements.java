package whatever.glucose_bt_ble;

import java.util.ArrayList;
import java.util.List;

public class GMDeviceMeasurements {

    private List<GMDevice> deviceList = new ArrayList<>();

    public GMDeviceMeasurements() {
    }

    public GMDeviceMeasurements(List<GMDevice> deviceList) {
        this.deviceList = deviceList;
    }

    public List<GMDevice> getDeviceList() {
        return deviceList;
    }

    public void setDeviceList(List<GMDevice> deviceList) {
        this.deviceList = deviceList;
    }
}
