package com.example.moneys;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "categories")
public class Category {
    public static final String TYPE_EXPENSE = "EXPENSE";
    public static final String TYPE_INCOME = "INCOME";

    @PrimaryKey(autoGenerate = true)
    private int id;
    private String name;
    private String iconName;
    private int color;
    private String type;

    public Category(String name, String iconName, int color, String type) {
        this.name = name;
        this.iconName = iconName;
        this.color = color;
        this.type = type;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getIconName() { return iconName; }
    public void setIconName(String iconName) { this.iconName = iconName; }
    public int getColor() { return color; }
    public void setColor(int color) { this.color = color; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}