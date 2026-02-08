package whatever.glucose_bt_ble;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SelectDeviceListAdapter extends RecyclerView.Adapter<SelectDeviceListAdapter.MyViewHolder> {
    private final List<Device> deviceList = Collections.synchronizedList(new ArrayList<>());

    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.device_list_item, parent, false);
        return new SelectDeviceListAdapter.MyViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        String name = deviceList.get(position).getName();
        if (name == null) {
            name = "Unknown";
        }
        String address = deviceList.get(position).getAddress();
        holder.deviceName.setText(name);
        holder.deviceAddress = address;
        holder.readButton.setOnClickListener(v -> {

            String selectedDeviceAddress = deviceList.get(position).getAddress();
            String selectedDeviceName = deviceList.get(position).getName();

            Context context = holder.itemView.getContext();
            readMeasurementsFromFile(context, selectedDeviceAddress);

            Intent intent = new Intent(context, ViewAllRecordsActivity.class);
            intent.putExtra("selected_device_name", selectedDeviceName);
            context.startActivity(intent);
        });

    }

    private void readMeasurementsFromFile(Context context, String selectedDeviceAddress) {

        GlucoseMeterReaderApp.allRecords = GlucoseMeterReaderApp.getStoredMeasurements(context)
                .getDeviceList()
                .stream()
                .filter(d -> d.getAddress().equals(selectedDeviceAddress))
                .map(GMDevice::getMeasurements)
                .findFirst()
                .orElse(new ArrayList<>());

    }

    @Override
    public int getItemCount() {
        return deviceList.size();
    }

    public void addDevice(String address, String name) {
        deviceList.add(new Device(address, name));
    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {

        public final TextView deviceName;
        public final Button readButton;
        public String deviceAddress;

        public MyViewHolder(@NonNull View itemView) {
            super(itemView);

            deviceName = itemView.findViewById(R.id.read_device_name);
            readButton = itemView.findViewById(R.id.read_button);
        }
    }

    static class Device {

        final String name;
        final String address;

        Device(String address, String name) {
            this.name = name;
            this.address = address;
        }

        String getAddress() {
            return address;
        }

        String getName() {
            return name;
        }
    }

}
