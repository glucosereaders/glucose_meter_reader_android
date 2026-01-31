package whatever.glucose_bt_ble;

import java.util.List;

public class GMDevice {
    private final String id;
    private final String name;
    private final List<GMMeasurement> measurementList;

    public GMDevice(String id, String name, List<GMMeasurement> measurementList) {
        this.id = id;
        this.name = name;
        this.measurementList = measurementList;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<GMMeasurement> getMeasurementList() {
        return measurementList;
    }
}
