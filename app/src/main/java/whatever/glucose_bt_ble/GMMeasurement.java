package whatever.glucose_bt_ble;

public class GMMeasurement {

    private final String ts;
    private final Float val;
    private final String ctx;

    public GMMeasurement(String ts, Float val, String ctx) {
        this.ts = ts;
        this.val = val;
        this.ctx = ctx;
    }

    public String getTs() {
        return ts;
    }

    public Float getVal() {
        return val;
    }

    public String getCtx() {
        return ctx;
    }
}
