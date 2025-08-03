package com.weidong.sudoku.network;

import com.weidong.sudoku.model.SudokuResult;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface SudokuApi {
    /**
     * 根据游戏模式获取数独谜题和答案
     * @param mode 0:简单, 1:普通, 2:困难, 3:特难
     */
    @GET("game/mode/{mode}")
    Call<SudokuResult> getSudokuGame(@Path("mode") int mode);
}