package whatever.glucose_bt_ble;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class StatusListAdapter extends RecyclerView.Adapter<StatusListAdapter.StatusTextViewHolder> {
    private final ArrayList<String> statusList = new ArrayList<>();

    public static class StatusTextViewHolder extends RecyclerView.ViewHolder {
        public TextView statusText;

        public StatusTextViewHolder(View itemView) {
            super(itemView);
            statusText = itemView.findViewById(R.id.text_view_item);
        }
    }

    @NonNull
    @Override
    public StatusTextViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.status_row_item, parent, false);
        return new StatusTextViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StatusTextViewHolder holder, int position) {
        String currentString = statusList.get(position);
        holder.statusText.setText(currentString);
    }

    @Override
    public int getItemCount() {
        return statusList.size();
    }

    void addStatus(String status) {
        String bullet = "\u2022";
        statusList.add(bullet + " " + status);
        notifyDataSetChanged();
    }

}

