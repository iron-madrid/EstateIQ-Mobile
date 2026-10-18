package com.estateiq.mobile.ui.stub;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import com.estateiq.mobile.R;
import com.estateiq.mobile.databinding.FragmentProfileBinding;
import com.google.android.material.tabs.TabLayoutMediator;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private TabLayoutMediator tabLayoutMediator;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupViewPager();
    }

    private void setupViewPager() {
        ProfilePagerAdapter adapter = new ProfilePagerAdapter(this);
        binding.viewPager.setAdapter(adapter);

        // Subtle luxury fade-in animation between tabs
        binding.viewPager.setPageTransformer((page, position) -> {
            if (position <= -1 || position >= 1) {
                page.setAlpha(0f);
            } else if (position == 0) {
                page.setAlpha(1f);
            } else {
                page.setAlpha(1f - Math.abs(position));
            }
        });

        tabLayoutMediator = new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText(R.string.tab_profile);
                    break;
                case 1:
                    tab.setText(R.string.tab_activity);
                    break;
                case 2:
                    tab.setText(R.string.tab_preferences);
                    break;
                default:
                    tab.setText("");
                    break;
            }
        });
        tabLayoutMediator.attach();
    }

    public void switchToTab(int position) {
        if (binding != null && binding.viewPager != null) {
            binding.viewPager.setCurrentItem(position, true);
        }
    }

    @Override
    public void onDestroyView() {
        if (tabLayoutMediator != null) {
            tabLayoutMediator.detach();
            tabLayoutMediator = null;
        }
        super.onDestroyView();
        binding = null;
    }

    private static class ProfilePagerAdapter extends FragmentStateAdapter {

        public ProfilePagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new ProfileTabFragment();
                case 1:
                    return new ActivityTabFragment();
                case 2:
                    return new PreferencesTabFragment();
                default:
                    return new ProfileTabFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
