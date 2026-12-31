package com.agonylua.smartKitchen.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.agonylua.smartKitchen.model.User;

import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class UserManager {
    private MutableLiveData<Boolean> tokenExpiredEvent = new MutableLiveData<>();
    private static final String PREF_NAME = "SmartKitchenApp";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_HOME_ID = "home_id";
    private static final String KEY_NICKNAME = "nickname";
    private static final String KEY_AVATAR = "avatar_url";
    private static final String KEY_CLIENTID = "clientId";
    private SharedPreferences sp;
    private SharedPreferences.Editor editor;
    private volatile User offlineUser;
    private static final String TAG = "UserManager";

    @Inject
    public UserManager(@ApplicationContext Context context) {
        sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = sp.edit();
    }


    // 离线用户仅在当前会话生效，保留真实用户的资料和 Token。
    public void setOfflineUser(User user) {
        offlineUser = user;
    }

    public User getOfflineUser() {
        return offlineUser;
    }

    public boolean isOfflineMode() {
        return offlineUser != null;
    }

    public LiveData<Boolean> getTokenExpiredEvent() {
        return tokenExpiredEvent;
    }

    public void triggerTokenExpired() {
        if (isOfflineMode()) return;
        clearToken();
        tokenExpiredEvent.postValue(true);
    }

    public void clearToken() {
        editor.remove(KEY_TOKEN);
        editor.apply();
    }

    // 保存登录用户信息
    public void saveUserInfo(String id, String homeId, String username, String nickname, String avatarUrl, String token) {
        editor.putString(KEY_USER_ID, id);
        editor.putString(KEY_USERNAME, username);
        editor.putString(KEY_HOME_ID, homeId);
        editor.putString(KEY_NICKNAME, nickname);
        editor.putString(KEY_AVATAR, avatarUrl);
        editor.putString(KEY_TOKEN, token);
        editor.apply(); // 异步提交
    }

    public void saveUser(String homeId, String nickname, String avatarUrl) {
        editor.putString(KEY_HOME_ID, homeId);
        editor.putString(KEY_NICKNAME, nickname);
        editor.putString(KEY_AVATAR, avatarUrl);
        editor.apply();
    }

    public void saveUser(String nickname, String avatarUrl) {
        editor.putString(KEY_NICKNAME, nickname);
        editor.putString(KEY_AVATAR, avatarUrl);
        editor.apply();
    }

    public Map<String, ?> getData() {
        return sp.getAll();
    }

    //-- Getter --//
    // 获取 Token
    public String getToken() {
        return isOfflineMode() ? "" : sp.getString(KEY_TOKEN, "");
    }

    //-- Setter --//
    // 设置 Token
    public void setToken(String token) {
        editor.putString(KEY_TOKEN, token);
        editor.apply();
    }

    // 获取用户ID
    public String getUserId() {
        User user = offlineUser;
        return user != null ? user.getUserId() : sp.getString(KEY_USER_ID, "");
    }

    // 设置用户ID
    public void setUserId(String userId) {
        editor.putString(KEY_USER_ID, userId);
        editor.apply();
    }

    // 获取用户名
    public String getUserName() {
        User user = offlineUser;
        return user != null ? user.getUsername() : sp.getString(KEY_USERNAME, "");
    }

    // 获取家庭ID
    public String getHomeId() {
        User user = offlineUser;
        return user != null ? user.getHomeId() : sp.getString(KEY_HOME_ID, "");
    }

    // 设置家庭ID
    public void setHomeId(String homeId) {
        editor.putString(KEY_HOME_ID, homeId);
        editor.apply();
    }

    // 获取头像URL
    public String getAvatarUrl() {
        User user = offlineUser;
        return user != null ? user.getAvatarUrl() : sp.getString(KEY_AVATAR, "");
    }

    // 设置头像URL
    public void setAvatarUrl(String url) {
        editor.putString(KEY_AVATAR, url);
        editor.apply();
    }

    // 获取昵称
    public String getNickName() {
        User user = offlineUser;
        return user != null ? user.getNickname() : sp.getString(KEY_NICKNAME, "未设置昵称");
    }

    // 设置用户名
    public void setUsername(String username) {
        editor.putString(KEY_USERNAME, username);
        editor.apply();
    }

    // 设置昵称
    public void setNickname(String nickname) {
        editor.putString(KEY_NICKNAME, nickname);
        editor.apply();
    }

    public String getClientId() {
        return sp.getString(KEY_CLIENTID, "");
    }

    public void setClientId(String clientId) {
        editor.putString(KEY_CLIENTID, clientId);
        editor.apply();
    }

    public boolean isLogIn() {
        return !getToken().isEmpty();
    }

    // 注销
    public void clear() {
        editor.clear();
        editor.apply();
    }
}
