package com.weidong.sudoku.view;

import static android.content.Context.MODE_PRIVATE;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.weidong.sudoku.R;
import com.weidong.sudoku.model.Players;
import com.weidong.sudoku.network.NetworkClient;
import com.weidong.sudoku.network.PlayerApi;
import com.weidong.sudoku.page.RecordsActivity;

import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;


public class MeFragment extends Fragment {
    private TextView tvNickname;
    private ImageView ivSetting;
    private TextView tvChallenges;  // tot
    private TextView tvSuccesses;   // count
    private LinearLayout llRecords;
    private TextView tvSignature;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_me, container, false);

        // 初始化视图
        tvNickname = view.findViewById(R.id.tv_nickname);
        ivSetting = view.findViewById(R.id.iv_setting);
        tvChallenges = view.findViewById(R.id.tv_challenges);
        tvSuccesses = view.findViewById(R.id.tv_successes);
        llRecords = view.findViewById(R.id.ll_records);
        tvSignature = view.findViewById(R.id.tv_signature);

        // 设置固定签名
        tvSignature.setText("—— 数独不孤独，你我来相逐；纵横九宫格，雄才天下合");

        // 设置昵称（从SharedPreferences读取）
        String nickname = getSavedNickname();
        tvNickname.setText("昵称: " + nickname);

        // 发起网络请求
        fetchPlayerData();

        // 设置点击事件
        ivSetting.setOnClickListener(v -> showNicknameDialog());

        // 修改这里：传递Players对象
        llRecords.setOnClickListener(v -> {
            if (currentPlayer != null) {
                Intent intent = new Intent(getActivity(), RecordsActivity.class);
                intent.putExtra("player_data", currentPlayer);
                startActivity(intent);
            } else {
                Toast.makeText(getActivity(), "数据加载中，请稍后再试", Toast.LENGTH_SHORT).show();
            }
        });

        return view;
    }

    // 获取应用唯一标识符（设备ID或自定义ID）
    private String getAppSpecificId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("device_id", Context.MODE_PRIVATE);
        String id = prefs.getString("unique_id", null);

        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString("unique_id", id).apply();
        }

        return id;
    }

    // 存储当前玩家数据
    private Players currentPlayer;

    private void fetchPlayerData() {
        String playerId = getAppSpecificId(requireContext());

        PlayerApi api = NetworkClient.getPlayerApi();
        Call<Players> call = api.findById(playerId);

        call.enqueue(new Callback<Players>() {
            @Override
            public void onResponse(Call<Players> call, Response<Players> response) {
                if (response.isSuccessful() && response.body() != null) {
                    currentPlayer = response.body(); // 保存玩家数据
                    // 更新UI
                    tvChallenges.setText(currentPlayer.getTot() + " 次");
                    tvSuccesses.setText(currentPlayer.getCount() + " 次");

                } else {
                    tvChallenges.setText("0 次");
                    tvSuccesses.setText("0 次");
                    currentPlayer = null;
                }
            }

            @Override
            public void onFailure(Call<Players> call, Throwable t) {
                tvChallenges.setText("0 次");
                tvSuccesses.setText("0 次");
                currentPlayer = null;
            }
        });
    }

    // 显示昵称修改对话框
    private void showNicknameDialog() {
        View dialogView = LayoutInflater.from(getActivity())
                .inflate(R.layout.dialog_nickname, null);
        final EditText etNickname = dialogView.findViewById(R.id.et_nickname);

        new AlertDialog.Builder(getActivity())
                .setTitle("修改昵称")
                .setView(dialogView)
                .setPositiveButton("确定", (dialog, which) -> {
                    String newNickname = etNickname.getText().toString().trim();
                    if (newNickname.isEmpty()) {
                        Toast.makeText(getActivity(), "昵称不能为空", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    saveNickname(newNickname);
                    tvNickname.setText("昵称: " + newNickname);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // 保存昵称到SharedPreferences
    private void saveNickname(String nickname) {
        SharedPreferences prefs = getActivity().getSharedPreferences("UserPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("nickname", nickname);
        editor.apply();
    }

    // 读取昵称（默认"东"）
    private String getSavedNickname() {
        SharedPreferences prefs = getActivity().getSharedPreferences("UserPrefs", MODE_PRIVATE);
        return prefs.getString("nickname", "东");
    }
}