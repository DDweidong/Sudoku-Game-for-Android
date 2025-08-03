package com.weidong.sudoku.model;

import com.google.gson.annotations.SerializedName;

public class Cell {
    @SerializedName("content")
    private int content;
    @SerializedName("nullable")
    private boolean nullable;

    public int getContent() {
        return content;
    }

    public void setContent(int content) {
        this.content = content;
    }

    public boolean isNullable() {
        return nullable;
    }

    public void setNullable(boolean nullable) {
        this.nullable = nullable;
    }
}