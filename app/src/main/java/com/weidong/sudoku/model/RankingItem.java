package com.weidong.sudoku.model;

import java.io.Serializable;

public class RankingItem implements Serializable {
    private int rank;
    private String nickname;
    private int value;
    private boolean isCurrentUser;  // 标记是否是当前用户

    public RankingItem(int rank, String nickname, int value, boolean isCurrentUser) {
        this.rank = rank;
        this.nickname = nickname;
        this.value = value;
        this.isCurrentUser = isCurrentUser;
    }

    // Getters
    public int getRank() { return rank; }
    public String getNickname() { return nickname; }
    public int getValue() { return value; }
    public boolean isCurrentUser() { return isCurrentUser; }
}