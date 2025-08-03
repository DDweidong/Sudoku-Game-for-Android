package com.weidong.sudoku.page;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.weidong.sudoku.R;
import com.weidong.sudoku.model.Players;

public class RecordsActivity extends AppCompatActivity {
    private TextView tvEasy, tvCommon, tvDifficult, tvHard;
    private Players player;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_records);

        // 初始化视图
        tvEasy = findViewById(R.id.tv_easy);
        tvCommon = findViewById(R.id.tv_common);
        tvDifficult = findViewById(R.id.tv_difficult);
        tvHard = findViewById(R.id.tv_hard);
        ImageView ivBack = findViewById(R.id.iv_back);

        // 获取传递的数据
        Intent intent = getIntent();
        player = (Players) intent.getSerializableExtra("player_data");

        // 设置返回按钮
        ivBack.setOnClickListener(v -> finish());

        // 显示记录
        displayRecords();
    }

    private void displayRecords() {
        if (player == null) {
            // 如果没有数据，显示默认提示
            tvEasy.setText("暂无成绩");
            tvCommon.setText("暂无成绩");
            tvDifficult.setText("暂无成绩");
            tvHard.setText("暂无成绩");
            return;
        }

        // 简单模式
        if (isValidRecord(player.getEasy())) {
            tvEasy.setText(String.format("%d 分钟完赛", player.getEasy()));
        } else {
            tvEasy.setText("暂无成绩");
        }

        // 普通模式
        if (isValidRecord(player.getCommon())) {
            tvCommon.setText(String.format("%d 分钟完赛", player.getCommon()));
        } else {
            tvCommon.setText("暂无成绩");
        }

        // 困难模式
        if (isValidRecord(player.getDifficult())) {
            tvDifficult.setText(String.format("%d 分钟完赛", player.getDifficult()));
        } else {
            tvDifficult.setText("暂无成绩");
        }

        // 特难模式
        if (isValidRecord(player.getHard())) {
            tvHard.setText(String.format("%d 分钟完赛", player.getHard()));
        } else {
            tvHard.setText("暂无成绩");
        }
    }

    // 检查记录是否有效（0 < value <= 1000）
    private boolean isValidRecord(Integer value) {
        return value != null && value >= 0 && value <= 1000;
    }
}