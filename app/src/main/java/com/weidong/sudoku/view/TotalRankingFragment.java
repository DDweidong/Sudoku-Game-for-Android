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
import com.weidong.sudoku.R;
import com.weidong.sudoku.adapter.RankingAdapter;
import com.weidong.sudoku.model.Players;
import com.weidong.sudoku.model.RankingItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class TotalRankingFragment extends Fragment {
    private RecyclerView rvRanking;
    private RankingAdapter adapter;
    private List<Players> playersList;
    private String deviceId;
    private TextView tvNoData;
    private static final String TAG = "TotalRanking";

    public static TotalRankingFragment newInstance(List<Players> playersList) {
        TotalRankingFragment fragment = new TotalRankingFragment();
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
            Log.d(TAG, "Received playersList size: " + (playersList != null ? playersList.size() : "null"));
        }
        // 获取设备ID
        deviceId = getAppSpecificId(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.ranking_list_total, container, false);

        // 初始化列表
        rvRanking = view.findViewById(R.id.rv_ranking);
        rvRanking.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RankingAdapter(requireContext());
        rvRanking.setAdapter(adapter);

        // 初始化 tvNoData
        tvNoData = view.findViewById(R.id.tv_no_data);

        // 显示数据
        displayData();

        return view;
    }

    private void displayData() {
        Log.d(TAG, "displayData() called with playersList size: " +
                (playersList != null ? playersList.size() : "null"));

        if (playersList == null || playersList.isEmpty()) {
            Log.d(TAG, "No players data available");
            adapter.setItems(new ArrayList<>());
            if (tvNoData != null) tvNoData.setVisibility(View.VISIBLE);
            return;
        }

        // 调试：打印所有玩家的count值
        for (Players player : playersList) {
            Log.d(TAG, "Player: " + player.getName() +
                    ", count: " + player.getCount() +
                    ", tot: " + player.getTot() +
                    ", id: " + player.getId());
        }

        // 使用count字段排序（降序）
        List<Players> sortedList = new ArrayList<>(playersList);
        Collections.sort(sortedList, (p1, p2) -> {
            Integer v1 = p1.getCount();
            Integer v2 = p2.getCount();
            return compareValues(v1, v2);
        });

        // 调试：打印排序后的列表
        for (Players player : sortedList) {
            Log.d(TAG, "Sorted: " + player.getName() +
                    ", value: " + player.getCount());
        }

        List<RankingItem> rankingItems = new ArrayList<>();
        int rank = 1;

        // 统计有效数据
        int validCount = 0;
        for (Players player : sortedList) {
            if (isValidValue(player.getCount())) {
                rankingItems.add(new RankingItem(rank++, player.getName(), player.getCount(), false));
                validCount++;
            }
        }
        Log.d(TAG, "Valid items: " + validCount + " out of " + sortedList.size());

        // 添加当前用户的个人数据
        Players currentUser = findCurrentUser();
        if (currentUser != null) {
            Log.d(TAG, "Current user found: " + currentUser.getName() +
                    ", value: " + currentUser.getCount());

            if (isValidValue(currentUser.getCount())) {
                int userRank = getRankForCurrentUser(sortedList, currentUser);
                rankingItems.add(new RankingItem(
                        userRank,
                        "我",
                        currentUser.getCount(),
                        true  // 标记为当前用户
                ));
                Log.d(TAG, "Added current user at rank: " + userRank);
            } else {
                Log.d(TAG, "Current user value is invalid: " + currentUser.getCount());
            }
        } else {
            Log.d(TAG, "Current user not found in the list");
        }

        // 调试：打印最终列表
        Log.d(TAG, "Final ranking items size: " + rankingItems.size());
        for (RankingItem item : rankingItems) {
            Log.d(TAG, "Rank: " + item.getRank() +
                    ", Name: " + item.getNickname() +
                    ", Value: " + item.getValue());
        }

        adapter.setItems(rankingItems);

        // 根据数据是否为空显示/隐藏"暂无数据"提示
        if (tvNoData != null) {
            tvNoData.setVisibility(rankingItems.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    // 比较值
    private int compareValues(Integer v1, Integer v2) {
        if (v1 == null && v2 == null) return 0;
        if (v1 == null) return 1;
        if (v2 == null) return -1;
        return v2 - v1; // 降序
    }

    // 检查值是否有效
    private boolean isValidValue(Integer value) {
        boolean isValid = value != null && value >= 0;
        Log.d(TAG, "isValidValue(" + value + ") = " + isValid);
        return isValid;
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

    private Players findCurrentUser() {
        if (playersList == null) return null;

        for (Players player : playersList) {
            if (player.getId().equals(deviceId)) {
                return player;
            }
        }
        return null;
    }

    private int getRankForCurrentUser(List<Players> sortedList, Players currentUser) {
        int rank = 1;
        Integer currentUserValue = currentUser.getCount();

        for (Players player : sortedList) {
            Integer value = player.getCount();
            if (isValidValue(value) &&
                    isValidValue(currentUserValue) &&
                    value > currentUserValue) {
                rank++;
            }
        }
        return rank;
    }
}