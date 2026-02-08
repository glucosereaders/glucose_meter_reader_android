package whatever.glucose_bt_ble;

import android.bluetooth.BluetoothDevice;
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

public class ScanningDeviceListAdapter extends RecyclerView.Adapter<ScanningDeviceListAdapter.MyViewHolder> {
    private final List<ScanningDeviceListAdapter.Device> deviceList = Collections.synchronizedList(new ArrayList<>());


    private static class Device {
        private final BluetoothDevice device;
        private boolean connected = true;

        public Device(BluetoothDevice device) {
            this.device = device;
        }

        public Device(BluetoothDevice device, boolean connected) {
            this.device = device;
            this.connected = connected;
        }

        public BluetoothDevice getDevice() {
            return device;
        }

        public boolean isConnected() {
            return connected;
        }

    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {
        public final TextView deviceName;
        public final Button connectButton;
        public String deviceAddress;

        public MyViewHolder(View v) {
            super(v);
            deviceName = v.findViewById(R.id.connect_device_name);
            connectButton = v.findViewById(R.id.connect_device_button);
        }
    }


    @NonNull
    @Override
    public ScanningDeviceListAdapter.MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.scanning_list_item, parent, false);
        return new MyViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        String name = deviceList.get(position).getDevice().getName();
        if (name == null) {
            name = "Unknown";
        }
        String address = deviceList.get(position).getDevice().getAddress();
        holder.deviceName.setText((position + 1) + ". " + name);
        holder.deviceAddress = address;
        boolean connected = deviceList.get(position).isConnected();
        if (!connected) {
            holder.connectButton.setEnabled(false);
        } else {
            holder.connectButton.setOnClickListener(v -> {
                Context context = holder.itemView.getContext();
                Intent intent = new Intent(context, ReadDeviceActivity.class);
                intent.putExtra("selected_device", deviceList.get(position).getDevice());
                context.startActivity(intent);
            });
        }

    }

    public void clear() {
        deviceList.clear();
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return deviceList.size();
    }


    public synchronized void addDevice(BluetoothDevice device, boolean connected) {
        if (hasDevice(device.getAddress())) {
            return;
        }
        deviceList.add(new Device(device, connected));
        notifyItemInserted(deviceList.size() - 1);
    }

    public boolean hasDevice(String deviceAddress) {
        return deviceList.stream().anyMatch(d -> d.getDevice().getAddress().equalsIgnoreCase(deviceAddress));
    }


}

