package com.weidong.sudoku.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.weidong.sudoku.R;
import com.weidong.sudoku.page.SudokuGameActivity;

public class HomeFragment extends Fragment {
    // 按钮引用
    private View btnSingle, btnOnline, btnBluetooth;
    private View btnEasy, btnMedium, btnHard, btnVeryHard;

    // 当前选中的模式和难度
    private String selectedMode = "单人模式";
    private String selectedDifficulty = "简单";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // 初始化所有按钮
        initButtons(view);

        // 设置默认选中状态
        setDefaultSelection();

        // 设置点击监听
        setupClickListeners();

        // 设置开始游戏按钮点击事件
        view.findViewById(R.id.btn_start).setOnClickListener(v -> startGame());

        return view;
    }

    private void initButtons(View view) {
        // 模式按钮
        btnSingle = view.findViewById(R.id.btn_single);
        btnOnline = view.findViewById(R.id.btn_online);
        btnBluetooth = view.findViewById(R.id.btn_bluetooth);

        // 难度按钮
        btnEasy = view.findViewById(R.id.btn_easy);
        btnMedium = view.findViewById(R.id.btn_medium);
        btnHard = view.findViewById(R.id.btn_hard);
        btnVeryHard = view.findViewById(R.id.btn_veryhard);
    }

    private void setDefaultSelection() {
        // 默认选中单人模式和简单难度
        selectModeButton(btnSingle, "单人模式");
        selectDifficultyButton(btnEasy, "简单");
    }

    private void setupClickListeners() {
        // 模式按钮点击处理
        btnSingle.setOnClickListener(v -> selectModeButton(btnSingle, "单人模式"));
        btnOnline.setOnClickListener(v -> selectModeButton(btnOnline, "网络对局"));
        btnBluetooth.setOnClickListener(v -> selectModeButton(btnBluetooth, "蓝牙对局"));

        // 难度按钮点击处理
        btnEasy.setOnClickListener(v -> selectDifficultyButton(btnEasy, "简单"));
        btnMedium.setOnClickListener(v -> selectDifficultyButton(btnMedium, "普通"));
        btnHard.setOnClickListener(v -> selectDifficultyButton(btnHard, "困难"));
        btnVeryHard.setOnClickListener(v -> selectDifficultyButton(btnVeryHard, "非常难"));
    }

    private void selectModeButton(View selectedButton, String mode) {
        // 重置所有模式按钮
        btnSingle.setSelected(false);
        btnOnline.setSelected(false);
        btnBluetooth.setSelected(false);

        // 设置选中状态
        selectedButton.setSelected(true);

        // 更新选中模式
        selectedMode = mode;
    }

    private void selectDifficultyButton(View selectedButton, String difficulty) {
        // 重置所有难度按钮
        btnEasy.setSelected(false);
        btnMedium.setSelected(false);
        btnHard.setSelected(false);
        btnVeryHard.setSelected(false);

        // 设置选中状态
        selectedButton.setSelected(true);

        // 更新选中难度
        selectedDifficulty = difficulty;
    }

    private void startGame() {
        // 创建Intent启动游戏Activity
        Intent intent = new Intent(getActivity(), SudokuGameActivity.class);

        // 传递参数
        intent.putExtra("GAME_MODE", selectedMode);
        intent.putExtra("GAME_DIFFICULTY", selectedDifficulty);

        // 启动Activity
        startActivity(intent);
    }
}