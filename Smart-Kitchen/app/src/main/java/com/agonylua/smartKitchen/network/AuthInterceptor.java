package com.agonylua.smartKitchen.network;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.agonylua.smartKitchen.utils.UserManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {

    private final UserManager userManager;

    public AuthInterceptor(UserManager userManager) {
        this.userManager = userManager;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        if (userManager.isOfflineMode()) {
            throw new IOException("离线模式下无法使用此功能");
        }
        Request originalRequest = chain.request();

        String token = userManager.getToken();

        if (token.isEmpty()) {
            return chain.proceed(originalRequest);
        }

        // 添加 Authorization 头
        Request newRequest = originalRequest.newBuilder()
                .addHeader("Authorization", "Bearer " + token)
                .build();

        Response response = chain.proceed(newRequest);

        if (response.code() == 401) {
            new Handler(Looper.getMainLooper()).post(() -> {
                if (token.equals(userManager.getToken())) userManager.triggerTokenExpired();
            });
        }

        return response;
    }
}
