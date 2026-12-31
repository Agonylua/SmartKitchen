package com.agonylua.smartKitchen.view;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.agonylua.smartKitchen.R;
import com.agonylua.smartKitchen.model.MqttLiveBus;
import com.agonylua.smartKitchen.model.User;
import com.agonylua.smartKitchen.network.MqttManager;
import com.agonylua.smartKitchen.utils.JsonUtils;
import com.agonylua.smartKitchen.utils.NetworkMonitor;
import com.agonylua.smartKitchen.utils.SnackbarUtils;
import com.agonylua.smartKitchen.utils.UserManager;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {
    private static final String STATE_OFFLINE_USER = "offline_user";

    @Inject
    public NetworkMonitor networkMonitor;

    @Inject
    public MqttManager mqttManager;

    @Inject
    public UserManager userManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 恢复系统回收前的离线页面，正常启动则重新由 Splash 选择模式。
        userManager.setOfflineUser(savedInstanceState == null ? null :
                JsonUtils.toObject(savedInstanceState.getString(STATE_OFFLINE_USER), User.class));
        setContentView(R.layout.activity_main);

        MqttLiveBus.getInstance().init(getApplicationContext());
        networkMonitor.startMonitoring();

        // 注册全局 Token 失效监听
        registerTokenExpiredObserver();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        if (userManager.isOfflineMode()) {
            outState.putString(STATE_OFFLINE_USER, JsonUtils.toJson(userManager.getOfflineUser()));
        }
        super.onSaveInstanceState(outState);
    }

    private void registerTokenExpiredObserver() {
        userManager.getTokenExpiredEvent().observe(this, isExpired -> {
            if (Boolean.TRUE.equals(isExpired) && !userManager.isOfflineMode()) {
                NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment);

                if (navController.getCurrentDestination() != null
                        && navController.getCurrentDestination().getId() != R.id.loginFragment
                        && navController.getCurrentDestination().getId() != R.id.splashFragment) {
                    SnackbarUtils.show(findViewById(android.R.id.content), "登录状态已过期，请重新登录");
                    navController.navigate(R.id.action_global_to_login);
                }
            }
        });
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        networkMonitor.stopMonitoring();
        mqttManager.disconnect();
    }
}
