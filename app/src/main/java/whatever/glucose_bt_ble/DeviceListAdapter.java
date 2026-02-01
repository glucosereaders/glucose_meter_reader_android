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

public class DeviceListAdapter extends RecyclerView.Adapter<DeviceListAdapter.MyViewHolder> {
    private final List<DeviceListAdapter.Device> deviceList = Collections.synchronizedList(new ArrayList<>());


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
        public final TextView itemTitle;
        public final Button connectButton;
        public String deviceAddress;

        public MyViewHolder(View v) {
            super(v);
            itemTitle = v.findViewById(R.id.item_title);
            connectButton = v.findViewById(R.id.item_button);
        }
    }


    @NonNull
    @Override
    public DeviceListAdapter.MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_layout, parent, false);
        return new MyViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        String name = deviceList.get(position).getDevice().getName();
        if (name == null) {
            name = "Unknown";
        }
        String address = deviceList.get(position).getDevice().getAddress();
        holder.itemTitle.setText(name);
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
        deviceList.add(new Device(device, connected));
        notifyItemInserted(deviceList.size() - 1);
    }

    public boolean hasDevice(String deviceAddress) {
        return deviceList.stream().anyMatch(d -> d.getDevice().getAddress().equalsIgnoreCase(deviceAddress));
    }


}

