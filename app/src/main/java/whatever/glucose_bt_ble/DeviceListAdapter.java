package whatever.glucose_bt_ble;

import static android.app.PendingIntent.getActivity;

import static androidx.core.content.ContextCompat.startActivity;

import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.stream.Collectors;

public class DeviceListAdapter extends RecyclerView.Adapter<DeviceListAdapter.MyViewHolder> {
    private List<DeviceListAdapter.Device> dataList;


    private static class Device {
        private BluetoothDevice device;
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

        public void setDevice(BluetoothDevice device) {
            this.device = device;
        }

        public boolean isConnected() {
            return connected;
        }

        public void setConnected(boolean connected) {
            this.connected = connected;
        }
    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {
        public TextView itemTitle;
        public Button connectButton;
        public String deviceAddress;

        public MyViewHolder(View v) {
            super(v);
            itemTitle = v.findViewById(R.id.item_title);
            connectButton = v.findViewById(R.id.item_button);
        }
    }

    public DeviceListAdapter(List<BluetoothDevice> dataList) {
        this.dataList = dataList.stream()
                .map(d -> new DeviceListAdapter.Device(d))
                .collect(Collectors.toList());
    }

    @Override
    public DeviceListAdapter.MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_layout, parent, false);
        return new MyViewHolder(v);
    }

    @Override
    public void onBindViewHolder(MyViewHolder holder, int position) {
        String name = dataList.get(position).getDevice().getName();
        if (name == null) {
            name = "Unknown";
        }
        String address = dataList.get(position).getDevice().getAddress();
        holder.itemTitle.setText(name);
        holder.deviceAddress = address;
        boolean connected = dataList.get(position).isConnected();
        if (!connected) {
            holder.connectButton.setEnabled(false);
        } else {
            holder.connectButton.setOnClickListener(v -> {
                Context context = holder.itemView.getContext();
                Toast.makeText(context, "Button was pressed: " + address, Toast.LENGTH_LONG).show();
                Intent intent = new Intent(context, ReadDeviceActivity.class);
                intent.putExtra("selected_device", dataList.get(position).getDevice());
                context.startActivity(intent);
            });
        }

    }

    @Override
    public int getItemCount() {
        return dataList.size();
    }

    public void updateConnectedDevices(List<BluetoothDevice> newList) {
        dataList = newList.stream()
                .map(d -> new DeviceListAdapter.Device(d, true))
                .collect(Collectors.toList());
        notifyDataSetChanged(); // Notifies the adapter that the data has changed
    }

    public void addDevice(BluetoothDevice device, boolean connected) {
        dataList.add(new Device(device, connected));
        notifyItemInserted(dataList.size() - 1);
    }

}

