package whatever.glucose_bt_ble;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

class GMDevice {
    private final String address;
    private final String name;
    private List<GMMeasurement> measurements;

    GMDevice(String address, String name) {
        this.address = address;
        this.name = name;
    }

    GMDevice(String address, String name, List<GMMeasurement> measurements) {
        this.address = address;
        this.name = name;
        this.measurements = measurements;
    }

    String getAddress() {
        return address;
    }

    String getName() {
        return name;
    }

    List<GMMeasurement> getMeasurements() {
        return measurements;
    }

    void setMeasurements(List<GMMeasurement> measurements) {
        this.measurements = Collections.unmodifiableList(new ArrayList<>(measurements));
    }
}
