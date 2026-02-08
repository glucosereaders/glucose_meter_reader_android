package whatever.glucose_bt_ble;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class TabPageAdapter extends FragmentStateAdapter {

    public TabPageAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new TableFragment();
            case 1:
                return new GraphFragment();
            default:
                return new TableFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 2; // Number of tabs
    }
}