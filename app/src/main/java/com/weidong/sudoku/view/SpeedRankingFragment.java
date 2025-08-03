package com.weidong.sudoku.view;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.tabs.TabLayout;
import com.weidong.sudoku.R;
import com.weidong.sudoku.adapter.RankingAdapter;
import com.weidong.sudoku.model.Players;
import com.weidong.sudoku.model.RankingItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class SpeedRankingFragment extends Fragment {
    private TabLayout tlSub;
    private RecyclerView rvRanking;
    private RankingAdapter adapter;
    private List<Players> playersList;
    private int currentTabPosition = 0;
    private String deviceId;
    private TextView tvNoData;
    private static final String TAG = "SpeedRanking";

    public static SpeedRankingFragment newInstance(List<Players> playersList) {
        SpeedRankingFragment fragment = new SpeedRankingFragment();
        Bundle args = new Bundle();
        args.putSerializable("playersList", new ArrayList<>(playersList));
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            playersList = (List<Players>) getArguments().getSerializable("playersList");
        }
        // 获取设备ID
        deviceId = getAppSpecificId(requireContext());
    }


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.ranking_list_speed, container, false);

        // 初始化子标签（简单榜/普通榜等）
        tlSub = view.findViewById(R.id.tl_sub);
        tlSub.addTab(tlSub.newTab().setText("简单榜"));
        tlSub.addTab(tlSub.newTab().setText("普通榜"));
        tlSub.addTab(tlSub.newTab().setText("困难榜"));
        tlSub.addTab(tlSub.newTab().setText("特难榜"));
        tlSub.setTabGravity(TabLayout.GRAVITY_CENTER); // 居中显示

        // 初始化列表
        rvRanking = view.findViewById(R.id.rv_ranking);
        rvRanking.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RankingAdapter(requireContext());
        rvRanking.setAdapter(adapter);

        // 初始化 tvNoData
        tvNoData = view.findViewById(R.id.tv_no_data);

        // 显示数据
        displayData(currentTabPosition);

        // 设置标签切换监听
        tlSub.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTabPosition = tab.getPosition();
                displayData(currentTabPosition);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        return view;
    }

    private void displayData(int position) {
        Log.d(TAG, "displayData() called for position: " + position);

        if (playersList == null || playersList.isEmpty()) {
            if (tvNoData != null) tvNoData.setVisibility(View.VISIBLE);
            adapter.setItems(new ArrayList<>());
            return;
        }

        List<Players> sortedList = new ArrayList<>(playersList);

        // 根据位置选择排序字段和排序方式
        Comparator<Players> comparator = null;
        switch (position) {
            case 0: // 简单榜
                comparator = (p1, p2) -> compareValues(p1.getEasy(), p2.getEasy());
                break;
            case 1: // 普通榜
                comparator = (p1, p2) -> compareValues(p1.getCommon(), p2.getCommon());
                break;
            case 2: // 困难榜
                comparator = (p1, p2) -> compareValues(p1.getDifficult(), p2.getDifficult());
                break;
            case 3: // 特难榜
                comparator = (p1, p2) -> compareValues(p1.getHard(), p2.getHard());
                break;
        }

        if (comparator != null) {
            Collections.sort(sortedList, comparator);
        }

        List<RankingItem> rankingItems = new ArrayList<>();
        int rank = 1;
        for (Players player : sortedList) {
            Integer value = getValueForPosition(player, position);
            if (isValidValue(value)) {
                rankingItems.add(new RankingItem(rank++, player.getName(), value, false));
            }
        }

        // 添加当前用户的个人数据
        Players currentUser = findCurrentUser();
        if (currentUser != null) {
            Integer userValue = getValueForPosition(currentUser, position);
            if (isValidValue(userValue)) {
                int userRank = getRankForCurrentUser(sortedList, currentUser, position);
                rankingItems.add(new RankingItem(
                        userRank,
                        "我",
                        userValue,
                        true
                ));
            }
        }

        adapter.setItems(rankingItems);

        // 根据数据是否为空显示/隐藏"暂无数据"提示
        if (tvNoData != null) {
            tvNoData.setVisibility(rankingItems.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    // 获取指定位置的值
    private Integer getValueForPosition(Players player, int position) {
        switch (position) {
            case 0: return player.getEasy();
            case 1: return player.getCommon();
            case 2: return player.getDifficult();
            case 3: return player.getHard();
            default: return null;
        }
    }

    // 检查值是否有效（0 <= value <= 1000）
    private boolean isValidValue(Integer value) {
        boolean isValid = value != null && value >= 0 && value <= 1000;
        Log.d(TAG, "isValidValue(" + value + ") = " + isValid);
        return isValid;
    }

    // 比较两个值
    private int compareValues(Integer v1, Integer v2) {
        // 处理 null 值
        if (v1 == null && v2 == null) return 0;
        if (v1 == null) return 1; // null 值排在后面
        if (v2 == null) return -1; // null 值排在后面

        // 处理 0 值和超过1000的值（表示无成绩）
        boolean v1Invalid = v1 < 0 || v1 > 1000;
        boolean v2Invalid = v2 < 0 || v2 > 1000;

        if (v1Invalid && v2Invalid) return 0;
        if (v1Invalid) return 1; // 无效值排在后面
        if (v2Invalid) return -1; // 无效值排在后面

        // 值越小排名越高
        return v1 - v2;
    }

    // 获取当前用户的排名
    private int getRankForCurrentUser(List<Players> sortedList, Players currentUser, int position) {
        int rank = 1;
        Integer currentUserValue = getValueForPosition(currentUser, position);

        for (Players player : sortedList) {
            Integer value = getValueForPosition(player, position);
            if (isValidValue(value) &&
                    isValidValue(currentUserValue) &&
                    compareValues(value, currentUserValue) < 0) {
                rank++;
            }
        }
        return rank;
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

    // 查找当前用户
    private Players findCurrentUser() {
        for (Players player : playersList) {
            if (player.getId().equals(deviceId)) {
                return player;
            }
        }
        return null;
    }
}