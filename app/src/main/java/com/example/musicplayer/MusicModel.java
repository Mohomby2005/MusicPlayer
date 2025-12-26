package com.example.musicplayer;
public class MusicModel {
    private String title;
    private String path;

    public MusicModel(String title, String path) {
        this.title = title;
        this.path = path;
    }

    public String getTitle() {
        return title;
    }

    public String getPath() {
        return path;
    }
}