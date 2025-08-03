package com.weidong.sudoku.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class SudokuResult {
    @SerializedName("puzzle")
    private List<Cell> puzzle;
    @SerializedName("solution")
    private List<Cell> solution;

    public List<Cell> getPuzzle() {
        return puzzle;
    }

    public void setPuzzle(List<Cell> puzzle) {
        this.puzzle = puzzle;
    }

    public List<Cell> getSolution() {
        return solution;
    }

    public void setSolution(List<Cell> solution) {
        this.solution = solution;
    }
}