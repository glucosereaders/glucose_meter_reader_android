package whatever.glucose_bt_ble;

import java.time.LocalDateTime;
import java.util.Objects;

public class GMMeasurement {

    private final Integer seqNo;
    private final LocalDateTime ts;
    private final Float val;
    private final String ctx;

    GMMeasurement(Integer seqNo, LocalDateTime ts, Float val, String ctx) {
        this.seqNo = seqNo;
        this.ts = ts;
        this.val = val;
        this.ctx = ctx;
    }

    public Integer getSeqNo() {
        return seqNo;
    }

    public LocalDateTime getTs() {
        return ts;
    }

    public Float getVal() {
        return val;
    }

    public String getCtx() {
        return ctx;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;

        GMMeasurement that = (GMMeasurement) o;
        return Objects.equals(seqNo, that.seqNo) && ts.equals(that.ts) && val.equals(that.val);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(seqNo);
        result = 31 * result + ts.hashCode();
        result = 31 * result + val.hashCode();
        return result;
    }
}
