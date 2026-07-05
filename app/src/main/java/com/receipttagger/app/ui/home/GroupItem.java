package com.receipttagger.app.ui.home;

public class GroupItem {

    public static final String TYPE_MONTH = "MONTH";
    public static final String TYPE_TAG = "TAG";
    public static final String TYPE_UNCLASSIFIED = "UNCLASSIFIED";

    public final String type;
    public final String key;
    public final String title;
    public final int count;
    public final long totalAmount;

    public GroupItem(String type, String key, String title, int count, long totalAmount) {
        this.type = type;
        this.key = key;
        this.title = title;
        this.count = count;
        this.totalAmount = totalAmount;
    }
}
