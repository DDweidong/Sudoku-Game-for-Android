package com.weidong.sudoku.network;

import com.weidong.sudoku.model.Players;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface PlayerApi {
    /**
     * 获取所有玩家排行榜数据
     */
    @GET("game/players")
    Call<List<Players>> getPlayers();

    /**
     * 根据ID查询单个玩家
     */
    @GET("game/players/{id}")
    Call<Players> findById(@Path("id") String id);

    /**
     * 创建或更新玩家信息
     * @param name 玩家昵称
     * @param id 玩家ID
     */
    @GET("game/players/{name}/{id}")
    Call<String> setPlayer(@Path("name") String name, @Path("id") String id);

    /**
     * 提交游戏成绩
     * @param mode 游戏模式 (0:简单, 1:普通, 2:困难, 3:非常难)
     * @param grade 用时(分钟)
     * @param id 玩家ID
     */
    @GET("game/{mode}/{grade}/{id}")
    Call<String> submitGameResult(
            @Path("mode") int mode,
            @Path("grade") int grade,
            @Path("id") String id);
}