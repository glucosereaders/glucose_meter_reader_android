package whatever.glucose_bt_ble;

import java.util.List;

public class GMDevice {
    String id;
    String name;
    List<GMMeasurement> measurementList;

    public GMDevice(String id, String name, List<GMMeasurement> measurementList) {
        this.id = id;
        this.name = name;
        this.measurementList = measurementList;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }
}
