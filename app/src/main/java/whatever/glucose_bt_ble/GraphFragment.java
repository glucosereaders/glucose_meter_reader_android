package whatever.glucose_bt_ble;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.github.mikephil.charting.model.GradientColor;


import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class GraphFragment extends Fragment {

    DeviceRecordsViewModel viewModel;
    TextView textView;

    private LineChart chart;


    public GraphFragment() {
        super(R.layout.measurements_graph);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(DeviceRecordsViewModel.class);
    }



    @Override
    public void onResume() {
        super.onResume();
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        textView = view.findViewById(R.id.text_view);

        chart = view.findViewById(R.id.chart);
        chart.setPinchZoom(true);
        chart.setScaleXEnabled(true);
        chart.setScaleYEnabled(false);

        XAxis xAxis = chart.getXAxis();
        xAxis.setGranularity(3600f);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);

        xAxis.setLabelRotationAngle(-45);
        chart.getDescription().setEnabled(false);

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value, AxisBase axis) {
                return (int) value + " units"; // Format as integer with units
            }
        });

        YAxis rightAxis = chart.getAxisRight();
        rightAxis.setEnabled(false);

        viewModel.getDeviceRecords().observe(getViewLifecycleOwner(), records -> {
            if (records != null) {
                Log.d("ChartFragment", "Records received: " + records.size());

                textView.setText("Number of records: " + records.size());

                float maxValue = records.stream().max(Comparator.comparing(GMMeasurement::getVal)).get().getVal();
                int maxIntValue = (int) maxValue;
                maxIntValue = ((maxIntValue / 10) + 1) * 10;

                xAxis.setValueFormatter(new TimeAxisValueFormatter(records.get(0).getTs()));
                leftAxis.setAxisMaximum(maxIntValue);

                setData(records);

                chart.invalidate();
            } else {
                textView.setText("Number of records: 0");
            }
        });
    }



    private void setData(List<GMMeasurement> records) {

        float start = 1f;

        ArrayList<Entry> values = new ArrayList<>();

        LocalDateTime firstRecordTS = records.get(0).getTs();

        for (GMMeasurement record : records) {
            LocalDateTime recordTS = record.getTs();
            Duration duration = Duration.between(firstRecordTS, recordTS);
            //Log.d("ChartFragment", "Duration: " + duration.getSeconds() + " seconds");
            values.add(new Entry(duration.getSeconds(), record.getVal()));
        }


        LineDataSet set1;

        if (chart.getData() != null &&
                chart.getData().getDataSetCount() > 0) {
            set1 = (LineDataSet) chart.getData().getDataSetByIndex(0);
            set1.setValues(values);
            chart.getData().notifyDataChanged();
            chart.notifyDataSetChanged();

        } else {
            set1 = new LineDataSet(values, "Glucose values");

            set1.setDrawIcons(false);

            int startColor1 = ContextCompat.getColor(getContext(), android.R.color.holo_orange_light);
            int startColor2 = ContextCompat.getColor(getContext(), android.R.color.holo_blue_light);
            int startColor3 = ContextCompat.getColor(getContext(), android.R.color.holo_orange_light);
            int startColor4 = ContextCompat.getColor(getContext(), android.R.color.holo_green_light);
            int startColor5 = ContextCompat.getColor(getContext(), android.R.color.holo_red_light);
            int endColor1 = ContextCompat.getColor(getContext(), android.R.color.holo_blue_dark);
            int endColor2 = ContextCompat.getColor(getContext(), android.R.color.holo_purple);
            int endColor3 = ContextCompat.getColor(getContext(), android.R.color.holo_green_dark);
            int endColor4 = ContextCompat.getColor(getContext(), android.R.color.holo_red_dark);
            int endColor5 = ContextCompat.getColor(getContext(), android.R.color.holo_orange_dark);

            List<GradientColor> gradientColors = new ArrayList<>();
            gradientColors.add(new GradientColor(startColor1, endColor1));
            gradientColors.add(new GradientColor(startColor2, endColor2));
            gradientColors.add(new GradientColor(startColor3, endColor3));
            gradientColors.add(new GradientColor(startColor4, endColor4));
            gradientColors.add(new GradientColor(startColor5, endColor5));

            set1.setGradientColors(gradientColors);

            ArrayList<ILineDataSet> dataSets = new ArrayList<>();
            dataSets.add(set1);

            LineData data = new LineData(dataSets);
            data.setValueTextSize(10f);


            chart.setData(data);
        }
    }
}
