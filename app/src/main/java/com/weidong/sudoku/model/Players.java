package com.weidong.sudoku.model;

import java.io.Serializable;

public class Players implements Serializable {
    private String id;
    private String name;
    private Integer count;
    private Integer easy;
    private Integer common;
    private Integer difficult;
    private Integer hard;
    private Integer tot;

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getCount() { return count; }
    public void setCount(Integer count) { this.count = count; }
    public Integer getEasy() { return easy; }
    public void setEasy(Integer easy) { this.easy = easy; }
    public Integer getCommon() { return common; }
    public void setCommon(Integer common) { this.common = common; }
    public Integer getDifficult() { return difficult; }
    public void setDifficult(Integer difficult) { this.difficult = difficult; }
    public Integer getHard() { return hard; }
    public void setHard(Integer hard) { this.hard = hard; }
    public Integer getTot() { return tot; }
    public void setTot(Integer tot) { this.tot = tot; }
}