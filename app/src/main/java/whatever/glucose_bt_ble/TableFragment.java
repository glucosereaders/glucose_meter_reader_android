package whatever.glucose_bt_ble;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class TableFragment extends Fragment {

    DeviceRecordsViewModel viewModel;
    TextView textView;

    MeasurementListAdapter adapter;

    public TableFragment() {
        super(R.layout.measurements_table);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(DeviceRecordsViewModel.class);
    }

    @Override
    public void onResume() {
        super.onResume();

        Log.d("TableFragment", "onResume called");


    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        textView = view.findViewById(R.id.text_view);

        // Setup RecyclerView (Logic moved from onCreateView for clarity)
        RecyclerView recyclerView = view.findViewById(R.id.measurement_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new MeasurementListAdapter();
        recyclerView.setAdapter(adapter);

        // 1. Observe the data correctly
        viewModel.getDeviceRecords().observe(getViewLifecycleOwner(), records -> {
            // 2. Null check
            if (records != null) {
                Log.d("TableFragment", "Records received: " + records.size());

                // 3. Update UI inside the observer
                textView.setText("Number of records: " + records.size());
                adapter.setRecords(records);
            } else {
                textView.setText("Number of records: 0");
            }
        });
    }

}
