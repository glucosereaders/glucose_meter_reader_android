package whatever.glucose_bt_ble;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class MeasuredDeviceListAdapter extends RecyclerView.Adapter<MeasuredDeviceListAdapter.MyViewHolder> {

    @NonNull
    @Override
    public MeasuredDeviceListAdapter.MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return null;
    }

    @Override
    public void onBindViewHolder(@NonNull MeasuredDeviceListAdapter.MyViewHolder holder, int position) {

    }

    @Override
    public int getItemCount() {
        return 0;
    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {

        public final TextView itemTitle;
        public final Button readButton;
        public String deviceAddress;
        public String deviceName;

        public MyViewHolder(@NonNull View itemView) {
            super(itemView);
            itemTitle = itemView.findViewById(R.id.connect_device_name);
            readButton = itemView.findViewById(R.id.connect_device_button);
        }

    }
}
