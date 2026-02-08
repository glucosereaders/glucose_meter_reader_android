package whatever.glucose_bt_ble;

import androidx.annotation.NonNull;

import java.time.LocalDateTime;

public class DeviceMeasurement {

    private final int seqNo;
    private final LocalDateTime timestamp;
    private final float glucoseConcentration;
    private final boolean recordIncludesContextInformation;

    public DeviceMeasurement(int seqNo, LocalDateTime timestamp, float glucoseConcentration, boolean recordIncludesContextInformation) {
        this.seqNo = seqNo;
        this.timestamp = timestamp;
        this.glucoseConcentration = glucoseConcentration;
        this.recordIncludesContextInformation = recordIncludesContextInformation;
    }

    public int getSeqNo() {
        return seqNo;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public float getGlucoseConcentration() {
        return glucoseConcentration;
    }

    public boolean isRecordIncludesContextInformation() {
        return recordIncludesContextInformation;
    }

    @NonNull
    @Override
    public String toString() {
        return "DeviceMeasurement{" +
                "seqNo=" + seqNo +
                ", timestamp=" + timestamp +
                ", glucoseConcentration=" + glucoseConcentration +
                ", recordIncludesContextInformation=" + recordIncludesContextInformation +
                '}';
    }
}
