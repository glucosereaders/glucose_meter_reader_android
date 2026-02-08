package whatever.glucose_bt_ble;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class MeasurementListAdapter extends RecyclerView.Adapter<MeasurementListAdapter.MyViewHolder> {
    private final List<GMMeasurement> measurementList = Collections.synchronizedList(new ArrayList<>());
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void setRecords(List<GMMeasurement> records) {
        measurementList.clear();
        measurementList.addAll(records);
        notifyDataSetChanged();
    }


    public static class MyViewHolder extends RecyclerView.ViewHolder {
        public final TextView itemSequenceNumber;

        public final TextView itemTimestamp;
        public final TextView itemValue;

        public MyViewHolder(View v) {
            super(v);
            itemSequenceNumber = v.findViewById(R.id.item_seq);
            itemTimestamp = v.findViewById(R.id.item_ts);
            itemValue = v.findViewById(R.id.item_value);
        }
    }


    @NonNull
    @Override
    public MeasurementListAdapter.MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.measurement_list_item, parent, false);
        return new MyViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        holder.itemSequenceNumber.setText(Integer.toString(measurementList.get(position).getSeqNo()));
        String formatDateTime = measurementList.get(position).getTs().format(formatter);
        holder.itemTimestamp.setText(formatDateTime);
        holder.itemValue.setText(Float.toString(measurementList.get(position).getVal()));
    }

    @Override
    public int getItemCount() {
        return measurementList.size();
    }


}

