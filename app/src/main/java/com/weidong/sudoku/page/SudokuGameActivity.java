package com.weidong.sudoku.page;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.weidong.sudoku.R;
import com.weidong.sudoku.model.Cell;
import com.weidong.sudoku.model.SudokuResult;
import com.weidong.sudoku.network.NetworkClient;
import com.weidong.sudoku.network.PlayerApi;
import com.weidong.sudoku.network.SudokuApi;
import com.weidong.sudoku.network.WebSocketManager;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.List;
import java.util.UUID;

import okhttp3.Response; // ✅ 关键：优先导入okhttp3.Response
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import retrofit2.Call;
import retrofit2.Callback;

public class SudokuGameActivity extends AppCompatActivity {
    private static final int GRID_SIZE = 9;
    private  TextView[][]  gridCells = new TextView[GRID_SIZE][GRID_SIZE];
    private boolean isEditingEnabled = false;
    private long startTime = 0;
    private List<Cell> puzzleData;
    private List<Cell> solutionData;
    private Handler handler = new Handler();
    private Runnable updateTimerRunnable;

    // 当前选中的单元格
    private int selectedRow = -1;
    private int selectedCol = -1;

    // 游戏模式和设备ID
    private int gameMode;
    private String deviceId;
    private String nickname;

    // WebSocket相关
    private WebSocketManager webSocketManager;
    private boolean isReady = false;
    private boolean isGameReady = false;
    // 在类成员变量处添加
    private Button btnReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sudoku_game);

        // 获取设备ID和昵称
        deviceId = getAppSpecificId(this);
        nickname = getSavedNickname();

        // 判断游戏模式
        String gameModeStr = getIntent().getStringExtra("GAME_MODE");
        boolean isNetworkGame = "网络对局".equals(gameModeStr);

        // ✅ 关键：在onCreate中初始化按钮
        btnReady = findViewById(R.id.btn_ready);
        // ✅ 关键：在这里设置准备按钮的点击监听器
        setupReadyButtonListener();

        //暂未实现蓝牙对局
        boolean isBluetoothGame = "蓝牙对局".equals(gameModeStr);
        if (isBluetoothGame) return;

        // 无论什么模式，都先创建/更新用户
        setupPlayerAndStartGame(isNetworkGame);

    }

    private String getAppSpecificId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("device_id", Context.MODE_PRIVATE);
        String id = prefs.getString("unique_id", null);

        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString("unique_id", id).apply();
        }

        return id;
    }

    private String getSavedNickname() {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        return prefs.getString("nickname", "东");
    }

    private void setupPlayerAndStartGame(boolean isNetworkGame) {
        PlayerApi playerApi = NetworkClient.getPlayerApi();
        Call<String> call = playerApi.setPlayer(nickname, deviceId);
        call.enqueue(new Callback<String>() {
            @Override
            public void onResponse(Call<String> call, retrofit2.Response<String> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // 用户创建/更新成功
                    gameMode = getModeValue();

                    if (isNetworkGame) {
                        // 网络对局模式需要初始化WebSocket
                        runOnUiThread(() -> {
                            findViewById(R.id.match_layout).setVisibility(View.VISIBLE);
                            initWebSocket();
                        });
                    } else {
                        // 其他模式直接获取游戏数据
                        runOnUiThread(() -> {
                            findViewById(R.id.match_layout).setVisibility(View.GONE);
                            fetchSudokuData(gameMode);
                        });
                    }
                } else {
                    // 即使用户创建失败，也尝试继续
                    Toast.makeText(SudokuGameActivity.this, "用户信息更新失败，但仍可继续游戏", Toast.LENGTH_SHORT).show();
                    handleGameStart(isNetworkGame);
                }
            }

            @Override
            public void onFailure(Call<String> call, Throwable t) {
                // 即使用户创建失败，也尝试继续
                Toast.makeText(SudokuGameActivity.this, "用户信息更新失败: " + t.getMessage() + "，但仍可继续游戏", Toast.LENGTH_SHORT).show();
                handleGameStart(isNetworkGame);
            }
        });
    }

    private void handleGameStart(boolean isNetworkGame) {
        runOnUiThread(() -> {
            gameMode = getModeValue();

            if (isNetworkGame) {
                findViewById(R.id.match_layout).setVisibility(View.VISIBLE);
                initWebSocket();
            } else {
                findViewById(R.id.match_layout).setVisibility(View.GONE);
                fetchSudokuData(gameMode);
            }
        });
    }

    private int getModeValue() {
        String difficulty = getIntent().getStringExtra("GAME_DIFFICULTY");
        switch (difficulty) {
            case "简单":
                return 0;
            case "普通":
                return 1;
            case "困难":
                return 2;
            case "非常难":
                return 3;
            default:
                return 0; // 默认简单
        }
    }

    private void initWebSocket() {
        // 构建WebSocket URL
        String url = "ws://10.0.2.2:8080/game/match/" + gameMode + "/" + nickname + "/" + deviceId;

        webSocketManager = new WebSocketManager(url);
        webSocketManager.setListener(new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                runOnUiThread(() -> {
                    // 明确设置 isReady 为 false
                    isReady = false;

                    TextView matchText = findViewById(R.id.match_text);
                    matchText.setText("匹配中...");

                    btnReady.setVisibility(View.VISIBLE);
                    btnReady.setEnabled(true);
                    btnReady.setText("准备");
                    Log.d("test", "连接成功");
                    btnReady.setBackgroundColor(Color.parseColor("#98FB98"));
                });
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                try {
                    JSONObject json = new JSONObject(text);

                    // 检查是否是rank响应
                    if (json.has("rank")) {
                        int rank = json.getInt("rank");
                        runOnUiThread(() -> {
                            Toast.makeText(SudokuGameActivity.this, "对局名次: 第" + rank + "名", Toast.LENGTH_SHORT).show();

                            // 关闭WebSocket连接
                            if (webSocketManager != null) {
                                webSocketManager.disconnect();
                            }
                        });
                        return;
                    }

                    // 检查是否是isGame消息
                    if (json.has("isGame")) {
                        boolean isGame = json.getBoolean("isGame");
                        JSONArray playersArray = json.getJSONArray("linkPlayers");

                        runOnUiThread(() -> {
                            updateMatchUI(isGame, playersArray);
                        });
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                    Log.e("SudokuGame", "解析JSON失败", e);
                }
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, okhttp3.Response response) {
                runOnUiThread(() -> {
                    String errorMessage = "连接错误";
                    if (t != null) {
                        errorMessage += ": " + t.getMessage();
                    }
                    if (response != null) {
                        errorMessage += " (HTTP " + response.code() + ")";
                    }
                    Toast.makeText(SudokuGameActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                });
            }
        });

        webSocketManager.connect();
    }

    private void updateMatchUI(boolean isGame, JSONArray playersArray) {
        TextView matchText = findViewById(R.id.match_text);
        if (isGame && !isGameReady) {
            matchText.setText("玩家已准备好，开始游戏");
            isGameReady = true;
            // 隐藏准备按钮
            //Button btnReady = findViewById(R.id.btn_ready);
            btnReady.setVisibility(View.GONE);
            // 获取数独数据
            fetchSudokuData(gameMode);
        } else {
            matchText.setText("等待玩家准备");
        }

        // 更新玩家列表
        LinearLayout playersContainer = findViewById(R.id.players_container);
        playersContainer.removeAllViews();

        try {
            for (int i = 0; i < playersArray.length(); i++) {
                JSONObject player = playersArray.getJSONObject(i);
                String name = player.optString("name", "未知玩家"); // 处理null情况
                boolean isReady = player.optBoolean("isReady", false); // 处理null情况

                // 创建玩家视图
                TextView playerView = new TextView(this);
                playerView.setGravity(Gravity.CENTER);
                playerView.setPadding(20, 12, 20, 12);
                playerView.setTextSize(20);

                // 限制名字长度（最多2个字）
                if (name != null && name.length() > 2) {
                    name = name.substring(0, 2) + "...";
                }

                playerView.setText(name);

                // 设置背景
                GradientDrawable drawable = new GradientDrawable();
                drawable.setCornerRadius(20);
                drawable.setStroke(1, Color.GRAY);

                if (isReady) {
                    drawable.setColor(Color.parseColor("#2196F3")); // 蓝色
                    playerView.setTextColor(Color.WHITE);
                } else {
                    drawable.setColor(Color.parseColor("#F5F5F5"));
                    playerView.setTextColor(Color.BLACK);
                }

                playerView.setBackground(drawable);

                // 添加到容器
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(0, 0, 15, 0);
                playersContainer.addView(playerView, params);
            }
        } catch (JSONException e) {
            e.printStackTrace();
            Log.e("SudokuGame", "解析玩家数据失败", e);
        }
    }

    private void sendReadyStatus() {
        Log.d("SudokuGame", "尝试发送准备状态: " + (webSocketManager != null && webSocketManager.isConnected() && !isReady));
        if (webSocketManager != null && webSocketManager.isConnected() && !isReady) {
            try {
                JSONObject json = new JSONObject();
                json.put("ID", deviceId);
                json.put("isReady", true);
                webSocketManager.send(json.toString());
                isReady = true;
            } catch (JSONException e) {
                Log.e("SudokuGame", "准备状态消息构建失败", e);
            }
        }
    }

    private void initUI() {
        // 获取屏幕宽度
        DisplayMetrics displayMetrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
        int screenWidth = displayMetrics.widthPixels;

        // 计算每个格子的大小（屏幕宽度的 80% / 9）
        int cellSize = (int) (screenWidth * 0.8f / 9);

        // 初始化棋盘
        LinearLayout boardContainer = findViewById(R.id.sudoku_board);
        for (int i = 0; i < GRID_SIZE; i++) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));

            for (int j = 0; j < GRID_SIZE; j++) {
                final int rowIndex = i;
                final int colIndex = j;

                TextView cell = new TextView(this);
                cell.setTextSize(14);
                // 关键修改：使用 Gravity.CENTER 代替 TEXT_ALIGNMENT_CENTER
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(4, 4, 4, 4);
                cell.setBackgroundResource(R.drawable.cell_background);
                cell.setTextColor(Color.BLACK);

                // 添加这行确保在布局中正确居中
                cell.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));

                // 设置单元格为正方形
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        cellSize,
                        cellSize
                );
                params.setMargins(1, 1, 1, 1); // 格子间距
                cell.setLayoutParams(params);

                // 添加触摸监听器
                cell.setOnTouchListener((v, event) -> {
                    if (event.getAction() == MotionEvent.ACTION_DOWN && isEditingEnabled) {
                        // 只处理可编辑单元格
                        if (puzzleData != null && puzzleData.get(rowIndex * GRID_SIZE + colIndex).getContent() == 0) {
                            selectCell(rowIndex, colIndex);
                            showNumberPad();
                        }
                    }
                    return true; // 消耗触摸事件
                });

                rowLayout.addView(cell);
                gridCells[i][j] = cell;
            }
            boardContainer.addView(rowLayout);
        }

        // 初始化数字输入面板
        initNumberPad();

        // 绑定按钮事件
        findViewById(R.id.btn_answer).setOnClickListener(v -> showSolution());
        findViewById(R.id.btn_exit).setOnClickListener(v -> finish());
        findViewById(R.id.btn_confirm).setOnClickListener(v -> checkResult());

    }

    // 设置准备按钮监听器
    private void setupReadyButtonListener() {
        btnReady.setOnClickListener(v -> {
            Log.d("WebSocket", "点击准备事件");
            if (!isReady) {
                // 禁用按钮，防止重复点击
                btnReady.setEnabled(false);
                btnReady.setText("已准备");
                btnReady.setBackgroundColor(Color.parseColor("#4CAF50"));

                // 发送准备状态
                sendReadyStatus();
            }
        });
    }

    private void initNumberPad() {
        // 数字按钮
        findViewById(R.id.btn_num_1).setOnClickListener(v -> enterNumber(1));
        findViewById(R.id.btn_num_2).setOnClickListener(v -> enterNumber(2));
        findViewById(R.id.btn_num_3).setOnClickListener(v -> enterNumber(3));
        findViewById(R.id.btn_num_4).setOnClickListener(v -> enterNumber(4));
        findViewById(R.id.btn_num_5).setOnClickListener(v -> enterNumber(5));
        findViewById(R.id.btn_num_6).setOnClickListener(v -> enterNumber(6));
        findViewById(R.id.btn_num_7).setOnClickListener(v -> enterNumber(7));
        findViewById(R.id.btn_num_8).setOnClickListener(v -> enterNumber(8));
        findViewById(R.id.btn_num_9).setOnClickListener(v -> enterNumber(9));

        // 清除按钮
        findViewById(R.id.btn_num_clear).setOnClickListener(v -> clearCell());
    }

    private void selectCell(int row, int col) {
        // 取消之前选中的单元格
        if (selectedRow >= 0 && selectedCol >= 0) {
            gridCells[selectedRow][selectedCol].setBackgroundResource(
                    gridCells[selectedRow][selectedCol].getTag().equals(true) ?
                            R.drawable.editable_cell : R.drawable.readonly_cell);
        }

        // 选中当前单元格
        selectedRow = row;
        selectedCol = col;
        gridCells[row][col].setBackgroundResource(R.drawable.selected_cell);
    }

    private void showNumberPad() {
        findViewById(R.id.number_pad).setVisibility(View.VISIBLE);
    }

    private void hideNumberPad() {
        findViewById(R.id.number_pad).setVisibility(View.GONE);
    }

    private void enterNumber(int number) {
        if (selectedRow < 0 || selectedCol < 0) return;

        // 设置单元格内容
        gridCells[selectedRow][selectedCol].setText(String.valueOf(number));
        gridCells[selectedRow][selectedCol].setTextColor(Color.RED);

        // 隐藏数字面板
        hideNumberPad();
    }

    private void clearCell() {
        if (selectedRow < 0 || selectedCol < 0) return;

        // 清除单元格内容
        gridCells[selectedRow][selectedCol].setText("");

        // 隐藏数字面板
        hideNumberPad();
    }

    private void fetchSudokuData(int mode) {
        SudokuApi sudokuApi = NetworkClient.getSudokuApi();
        Call<SudokuResult> call = sudokuApi.getSudokuGame(mode);

        call.enqueue(new Callback<SudokuResult>() {
            @Override
            public void onResponse(Call<SudokuResult> call, retrofit2.Response<SudokuResult> response) { // ✅ 使用全限定名
                if (response.isSuccessful() && response.body() != null) {
                    puzzleData = response.body().getPuzzle();
                    solutionData = response.body().getSolution();
                    // 初始化UI
                    initUI();
                    // 渲染棋盘
                    renderSudokuBoard();
                    // 重置游戏状态
                    resetGameState();

                    // 开始计时
                    //startTime = System.currentTimeMillis();
                    //startTimer();
                    //isEditingEnabled = true;
                } else {
                    Toast.makeText(SudokuGameActivity.this, "获取数据失败", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<SudokuResult> call, Throwable t) {
                Toast.makeText(SudokuGameActivity.this, "网络请求失败: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void renderSudokuBoard() {
        for (int i = 0; i < puzzleData.size(); i++) {
            int row = i / GRID_SIZE;
            int col = i % GRID_SIZE;
            Cell cellData = puzzleData.get(i);
            TextView cell = gridCells[row][col];

            if (cellData.getContent() != 0) {
                cell.setText(String.valueOf(cellData.getContent()));
                cell.setTag(false); // 不可编辑
                cell.setBackgroundResource(R.drawable.readonly_cell);
                cell.setTextColor(Color.BLACK);
            } else {
                cell.setText("");
                cell.setTag(true); // 可编辑
                cell.setBackgroundResource(R.drawable.editable_cell);
                cell.setTextColor(Color.RED);
            }
        }
    }

    private void startTimer() {
        updateTimerRunnable = new Runnable() {
            @Override
            public void run() {
                long elapsed = System.currentTimeMillis() - startTime;
                String time = formatTime(elapsed);
                runOnUiThread(() -> {
                    ((TextView) findViewById(R.id.text_time)).setText("用时: " + time);
                });
                handler.postDelayed(this, 100);
            }
        };
        handler.post(updateTimerRunnable);
    }

    private String formatTime(long millis) {
        int seconds = (int) (millis / 1000) % 60;
        int minutes = (int) ((millis / (1000 * 60)) % 60);
        int hours = (int) (millis / (1000 * 60 * 60));
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    private void resetGameState() {
        // 重置计时器
        startTime = System.currentTimeMillis();
        startTimer();

        // 启用编辑
        isEditingEnabled = true;

        // 启用确认结果按钮
        Button btnConfirm = findViewById(R.id.btn_confirm);
        btnConfirm.setEnabled(true);

        // 重置准备状态
        isReady = false;

        // 隐藏数字面板
        hideNumberPad();
    }

    private void showSolution() {
        handler.removeCallbacks(updateTimerRunnable); // 停止计时

        // 保存当前编辑状态
        boolean wasEditingEnabled = isEditingEnabled;

        // 临时启用编辑，以便可以显示答案
        isEditingEnabled = true;

        for (int i = 0; i < solutionData.size(); i++) {
            int row = i / GRID_SIZE;
            int col = i % GRID_SIZE;
            Cell cellData = solutionData.get(i);
            TextView cell = gridCells[row][col];

            cell.setText(String.valueOf(cellData.getContent()));
            cell.setTag(false);
            cell.setBackgroundResource(R.drawable.readonly_cell);
            cell.setTextColor(Color.BLACK);
        }

        // 恢复编辑状态
        isEditingEnabled = wasEditingEnabled;

        hideNumberPad(); // 隐藏数字面板

        // 禁用确认结果按钮
        Button btnConfirm = findViewById(R.id.btn_confirm);
        btnConfirm.setEnabled(false);

        // 提示用户可以继续确认结果
        Toast.makeText(this, "答案已显示", Toast.LENGTH_SHORT).show();
    }

    private void checkResult() {
        boolean isCorrect = true;
        int errors = 0;

        for (int i = 0; i < puzzleData.size(); i++) {
            int row = i / GRID_SIZE;
            int col = i % GRID_SIZE;
            TextView cell = gridCells[row][col];

            // 只检查可编辑的单元格
            if (puzzleData.get(i).getContent() == 0) {
                String userInput = cell.getText().toString();
                int expected = solutionData.get(i).getContent();

                if (userInput.isEmpty() || Integer.parseInt(userInput) != expected) {
                    cell.setBackgroundResource(R.drawable.error_cell);
                    isCorrect = false;
                    errors++;
                }
            }
        }

        if (isCorrect) {
            // 计算用时（分钟）
            long elapsed = System.currentTimeMillis() - startTime;
            int minutes = (int) (elapsed / (1000 * 60));

            Toast.makeText(this, "恭喜！全部正确", Toast.LENGTH_SHORT).show();
            handler.removeCallbacks(updateTimerRunnable);

            // 判断是否是网络对局模式
            String gameModeStr = getIntent().getStringExtra("GAME_MODE");
            boolean isNetworkGame = "网络对局".equals(gameModeStr);

            if (isNetworkGame) {
                // 网络对局模式，发送结果到服务器
                sendGameResultToServer(minutes);
            } else {
                // 单人模式，提交成绩到服务器
                submitGameResult(minutes);
            }
        } else {
            Toast.makeText(this, "有 " + errors + " 个错误", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendGameResultToServer(int minutes) {
        if (webSocketManager != null && webSocketManager.isConnected()) {
            try {
                JSONObject json = new JSONObject();
                json.put("ID", deviceId);
                json.put("type", gameMode);
                json.put("grade", minutes);
                json.put("isOver", true);

                webSocketManager.send(json.toString());

                // 禁用确认结果按钮，等待服务器响应
                Button btnConfirm = findViewById(R.id.btn_confirm);
                btnConfirm.setEnabled(false);

                Toast.makeText(this, "正在提交对局结果...", Toast.LENGTH_SHORT).show();
            } catch (JSONException e) {
                Log.e("SudokuGame", "构建游戏结果消息失败", e);
                Toast.makeText(this, "发送游戏结果失败", Toast.LENGTH_SHORT).show();

                // 重新启用确认结果按钮
                Button btnConfirm = findViewById(R.id.btn_confirm);
                btnConfirm.setEnabled(true);
            }
        } else {
            Log.e("SudokuGame", "WebSocket未连接");
            Toast.makeText(this, "无法发送游戏结果", Toast.LENGTH_SHORT).show();

            // 重新启用确认结果按钮
            Button btnConfirm = findViewById(R.id.btn_confirm);
            btnConfirm.setEnabled(true);
        }
    }

    private void submitGameResult(int minutes) {
        PlayerApi playerApi = NetworkClient.getPlayerApi();
        Call<String> call = playerApi.submitGameResult(gameMode, minutes, deviceId);

        call.enqueue(new Callback<String>() {
            @Override
            public void onResponse(Call<String> call, retrofit2.Response<String> response) { // ✅ 使用全限定名
                // 直接显示后端返回的消息，无论HTTP状态码如何
                if (response.body() != null) {
                    Toast.makeText(SudokuGameActivity.this, response.body(), Toast.LENGTH_SHORT).show();
                    // 根据结果更新UI
                    if (response.body().contains("记录更新成功")) {
                        TextView timeView = findViewById(R.id.text_time);
                        timeView.setTextColor(Color.GREEN);
                    }
                } else if (response.errorBody() != null) {
                    try {
                        String errorBody = response.errorBody().string();
                        Toast.makeText(SudokuGameActivity.this, errorBody, Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(SudokuGameActivity.this, "成绩提交失败", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(SudokuGameActivity.this, "成绩提交失败", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<String> call, Throwable t) {
                Toast.makeText(SudokuGameActivity.this, "成绩提交失败: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 清理计时器
        handler.removeCallbacks(updateTimerRunnable);

        // 断开WebSocket连接
        if (webSocketManager != null) {
            webSocketManager.disconnect();
        }
    }
}

