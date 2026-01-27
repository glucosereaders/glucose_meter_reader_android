package whatever.glucose_bt_ble;

public class GMMeasurement {

    String ts;
    Float val;
    String ctx;

    public GMMeasurement(String ts, Float val, String ctx) {
        this.ts = ts;
        this.val = val;
        this.ctx = ctx;
    }

    public String getTs() {
        return ts;
    }

    public void setTs(String ts) {
        this.ts = ts;
    }

    public Float getVal() {
        return val;
    }

}
