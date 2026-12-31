package com.agonylua.smartKitchen.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.util.Map;

@Entity(tableName = "users")
public class User {
    @PrimaryKey
    @NonNull
    private String userId;
    private String username;
    private String nickname;
    private String avatarUrl;
    private String homeId;

    public User(@NonNull String userId, String username, String nickname, String avatarUrl, String homeId) {
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
        this.avatarUrl = avatarUrl;
        this.homeId = homeId;
    }

    @Ignore
    public User(Map<String, String> users) {
        this(users.get("userId"), users.get("userName"), users.get("nickName"),
                users.get("avatarUrl"), users.get("homeId"));
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getHomeId() {
        return homeId;
    }
}
