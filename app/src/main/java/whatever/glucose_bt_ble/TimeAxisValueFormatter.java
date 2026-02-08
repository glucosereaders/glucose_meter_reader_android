package whatever.glucose_bt_ble;

import com.github.mikephil.charting.formatter.ValueFormatter;

import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class TimeAxisValueFormatter extends ValueFormatter {
    private final LocalDateTime baseTimestamp;
    private final DateTimeFormatter formatter;

    public TimeAxisValueFormatter(LocalDateTime baseTimestamp) {
        this.baseTimestamp = baseTimestamp;
        formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    }

    @Override
    public String getFormattedValue(float value) {
        // Convert relative float time back to actual timestamp (in milliseconds)
        LocalDateTime actualTimestamp = baseTimestamp.plus(Duration.ofSeconds((long) value));
        return formatter.format(actualTimestamp);
    }
}