package com.weidong.sudoku.view;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.weidong.sudoku.R;
import com.weidong.sudoku.model.Players;
import com.weidong.sudoku.network.NetworkClient;
import com.weidong.sudoku.network.PlayerApi;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RankingFragment extends Fragment {
    private TabLayout tlMain;
    private ViewPager2 vpMain;
    private TextView tvNoData;
    private ProgressBar pbLoading;
    private MainAdapter adapter;
    private List<Players> playersList = new ArrayList<>();
    private String deviceId;
    private boolean isDataLoaded = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_ranking, container, false);

        // 初始化视图
        tlMain = view.findViewById(R.id.tl_main);
        vpMain = view.findViewById(R.id.vp_main);
        tvNoData = view.findViewById(R.id.tv_no_data);
        pbLoading = view.findViewById(R.id.pb_loading);

        // 获取设备ID
        deviceId = getAppSpecificId(requireContext());

        // 初始化适配器 - 初始时没有数据，显示加载状态
        adapter = new MainAdapter(this);
        vpMain.setAdapter(adapter);

        // 绑定标签与内容（暂时不设置标签，等数据加载完成后再设置）
        // new TabLayoutMediator(...).attach();

        // 发起网络请求
        fetchRankingData();

        return view;
    }

    private void fetchRankingData() {
        pbLoading.setVisibility(View.VISIBLE);
        tvNoData.setVisibility(View.GONE);

        PlayerApi api = NetworkClient.getPlayerApi();
        Call<List<Players>> call = api.getPlayers();

        call.enqueue(new Callback<List<Players>>() {
            @Override
            public void onResponse(Call<List<Players>> call, Response<List<Players>> response) {
                pbLoading.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    playersList = response.body();
                    isDataLoaded = true;

                    Log.d("Ranking", "Data loaded: " + playersList.size() + " players");

                    // 数据加载完成后，设置标签和更新适配器
                    setupTabsAndAdapter();
                } else {
                    tvNoData.setVisibility(View.VISIBLE);
                    tvNoData.setText("获取排行榜数据失败");
                    Log.e("Ranking", "Failed to get data. Code: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<Players>> call, Throwable t) {
                pbLoading.setVisibility(View.GONE);
                tvNoData.setVisibility(View.VISIBLE);
                tvNoData.setText("网络连接失败: " + t.getMessage());
                Log.e("Ranking", "Network error", t);
            }
        });
    }

    // 数据加载完成后设置标签和适配器
    private void setupTabsAndAdapter() {
        // 设置主标签
        tlMain.removeAllTabs();
        tlMain.addTab(tlMain.newTab().setText("总数榜"));
        tlMain.addTab(tlMain.newTab().setText("速度榜"));

        // 更新适配器
        adapter.updateData(playersList);
        adapter.notifyDataSetChanged();

        // 绑定标签与内容
        new TabLayoutMediator(tlMain, vpMain, (tab, position) -> {
            switch (position) {
                case 0: tab.setText("总数榜"); break;
                case 1: tab.setText("速度榜"); break;
            }
        }).attach();
    }

    // 获取设备ID
    private String getAppSpecificId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("device_id", Context.MODE_PRIVATE);
        String id = prefs.getString("unique_id", null);

        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString("unique_id", id).apply();
        }

        return id;
    }

    private static class MainAdapter extends FragmentStateAdapter {
        private List<Players> playersList = new ArrayList<>();
        private final RankingFragment parentFragment;

        public MainAdapter(@NonNull RankingFragment fragment) {
            super(fragment);
            this.parentFragment = fragment;
        }

        public void updateData(List<Players> playersList) {
            this.playersList = new ArrayList<>(playersList);
            Log.d("Ranking", "Adapter updated with " + playersList.size() + " players");
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            // 关键修复：这里保证数据一定存在
            Log.d("Ranking", "Creating fragment for position: " + position + " with " + playersList.size() + " players");

            if (position == 0) {
                Log.e("Ranking", "playersList: " + playersList); // 这里一定会执行
                return TotalRankingFragment.newInstance(new ArrayList<>(playersList));
            } else {
                return SpeedRankingFragment.newInstance(new ArrayList<>(playersList));
            }
        }

        @Override
        public int getItemCount() {
            // 只有数据加载完成后才返回2个页面
            return parentFragment.isDataLoaded ? 2 : 0;
        }
    }
}