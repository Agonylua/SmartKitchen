package com.agonylua.smartKitchen.repository;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.agonylua.smartKitchen.common.ApiResponse;
import com.agonylua.smartKitchen.common.LoginRequest;
import com.agonylua.smartKitchen.common.RegisterRequest;
import com.agonylua.smartKitchen.database.OfflineDatabase;
import com.agonylua.smartKitchen.database.dao.HomeDao;
import com.agonylua.smartKitchen.database.entity.Device;
import com.agonylua.smartKitchen.database.entity.Home;
import com.agonylua.smartKitchen.dto.UserDTO;
import com.agonylua.smartKitchen.model.User;
import com.agonylua.smartKitchen.network.RetrofitClient;
import com.agonylua.smartKitchen.utils.NetworkMonitor;
import com.agonylua.smartKitchen.utils.ThreadPoolUtils;
import com.agonylua.smartKitchen.utils.UserManager;

import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.Lazy;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class LoginRepository {
    private final String TAG = "poserCallback";
    private NetworkMonitor networkMonitor;
    private RetrofitClient retrofit;
    private UserManager userManager;
    private final Lazy<OfflineDatabase> offlineDatabase;
    private HomeDao homeDao;

    @Inject
    public LoginRepository(RetrofitClient retrofit, Lazy<OfflineDatabase> offlineDatabase, HomeDao homeDao,
                           UserManager userManager, NetworkMonitor networkMonitor) {
        this.retrofit = retrofit;
        this.offlineDatabase = offlineDatabase;
        this.homeDao = homeDao;
        this.userManager = userManager;
        this.networkMonitor = networkMonitor;
    }

    public void login(String username, String password, final LoginCallback callback) {

        LoginRequest request = new LoginRequest(username, password);
        retrofit.getApi().login(request).enqueue(new Callback<ApiResponse<UserDTO>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<UserDTO>> call, @NonNull Response<ApiResponse<UserDTO>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<UserDTO> body = response.body();

                    if (body.getData() != null && body.getData().getToken() != null) {
                        // 回调成功
                        userManager.saveUserInfo(
                                body.getData().getUserId(),
                                body.getData().getHomeId(),
                                body.getData().getUsername(),
                                body.getData().getNickname(),
                                body.getData().getAvatarUrl(),
                                body.getData().getToken()
                        );
                        Log.d(TAG, "onResponse: 用户信息保存成功，AvatarUrl: " + body.getData().getAvatarUrl());
                        callback.onSuccess();
                        Log.i(TAG, "登陆成功信息: " + body.getData());
                        getHomeInfo(body.getData().getHomeId(), new LoginCallback() {
                            @Override
                            public void onSuccess() {
                            }

                            @Override
                            public void onError(String message) {
                                Log.e(TAG, "家庭信息获取失败: " + message);
                            }
                        });
                    } else {
                        // 数据为空或Token为空，视为失败
                        callback.onError(body.getMessage());
                        Log.i(TAG, "登陆失败" + body.getMessage());
                    }
                } else {
                    // HTTP 请求成功但业务失败 (如 404, 500)
                    callback.onError("登录请求失败");
                    Log.i(TAG, "登录请求被拒绝: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<UserDTO>> call, @NonNull Throwable t) {
                String msg = t.getMessage() != null ? t.getMessage() : "未知错误";
                callback.onError("服务器连接错误");
                Log.e(TAG, "onFailure: " + msg);
            }
        });
    }

    public void tokenValidate(final ValidateCallback callback) {
        if (!userManager.isLogIn()) {
            callback.onVerify(false);
            return; // 没有 Token 时直接返回 false，这样在外部服务器连通的前提下就可以进入登录界面
        }
        retrofit.getApi().validateToken().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                Log.d(TAG, "onResponse: " + response.code());
                // 处理服务器响应
                if (response.isSuccessful()) {
                    // HTTP 200 OK -> Token 有效
                    callback.onVerify(true);
                    getHomeInfo(userManager.getHomeId(), new LoginCallback() {
                        @Override
                        public void onSuccess() {
                            Log.d(TAG, "onSuccess: " + "家庭信息获取成功");
                        }

                        @Override
                        public void onError(String message) {
                            Log.e(TAG, "家庭信息获取失败: " + message);
                        }
                    });
                } else {
                    // HTTP 401/403 -> Token 过期或非法
                    callback.onVerify(false);
                }
            }

            @Override
            public void onFailure(@NonNull Call call, @NonNull Throwable t) {
                String msg = t.getMessage() != null ? t.getMessage() : "未知错误";
                Log.e(TAG, "onFailure: " + msg);
                callback.onFailure("服务器连接失败");
            }
        });
    }

    public void getHomeInfo(String homeId, LoginCallback callback) {
        Log.d(TAG, "getHomeInfo: 请求家庭信息，homeId=" + homeId);
        retrofit.getApi().getHomeInfo(homeId).enqueue(new Callback<ApiResponse<Home>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Home>> call, @NonNull Response<ApiResponse<Home>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Home> apiResponse = response.body();
                    if (apiResponse.getCode() == 200) {
                        ThreadPoolUtils.getInstance().execute(() -> {
                            homeDao.clearAll();
                            homeDao.insertAll(apiResponse.getData());
                        });
                        callback.onSuccess();
                    } else {
                        callback.onError(apiResponse.getMessage());
                    }
                } else {
                    callback.onError("服务器错误: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Home>> call, @NonNull Throwable t) {
                callback.onError("网络连接失败: " + t.getMessage());
            }
        });
    }

    public void register(String reqUserName, String reqNickname, String reqPassword, final LoginCallback callback) {
        RegisterRequest request = new RegisterRequest(reqUserName, reqPassword, reqNickname);
        retrofit.getApi().register(request).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Void>> call, @NonNull Response<ApiResponse<Void>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Void> body = response.body();
                    if (body.getCode() == 200) {
                        callback.onSuccess();
                    } else {
                        callback.onError(body.getMessage());
                    }
                } else {
                    callback.onError("注册失败，请稍后再试");
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Void>> call, @NonNull Throwable t) {
                callback.onError("服务器连接错误");
            }
        });
    }

    public void validateNetwork(ValidateCallback callback) {
        if (!networkMonitor.isInternetReachable()) {
            callback.onVerify(false);
            return;
        }
        ThreadPoolUtils.getInstance().execute(() -> {
            try {
                String ipPort = RetrofitClient.IP_PORT;
                String ip = ipPort;
                int port = 80;
                if (ipPort.contains(":")) {
                    String[] parts = ipPort.split(":");
                    ip = parts[0];
                    port = Integer.parseInt(parts[1]);
                }
                java.net.Socket socket = new java.net.Socket();
                // 测试连接当前服务器IP和端口是否可通（超时2秒）
                socket.connect(new java.net.InetSocketAddress(ip, port), 2000);
                socket.close();
                callback.onVerify(true);
            } catch (Exception e) {
                Log.e(TAG, "Server ping failed: " + e.getMessage());
                callback.onVerify(false);
            }
        });
    }

    private static final String DEMO_HOME_ID = "d6J5Gp";

    @WorkerThread
    public User offlineData() {
        OfflineDatabase db = offlineDatabase.get();
        User owner = new User("000000", "admin", "示例用户",
                "android.resource://com.agonylua.smartKitchen/mipmap/ic_launcher", DEMO_HOME_ID);
        Home home = new Home(DEMO_HOME_ID, "admin的家", owner.getUserId(), List.of(owner.getUserId()));
        List<Device> devices = List.of(
                demoDevice("SK-C001", "智能电饭煲", "RICE_COOKER", "ONLINE", "COOK_RICE", 53,
                        Map.of("remainTime", "2947", "progress", "1", "power", "800")),
                demoDevice("SK-D001", "智能洗碗机", "DISHWASHER", "ONLINE", "IDLE", 0,
                        Map.of("dishwasherSalt", "false", "dishwasherRinseAid", "false",
                                "progress", "0", "power", "4")),
                demoDevice("SK-M001", "智能微波炉", "MICROWAVE", "ONLINE", "IDLE", 10,
                        Map.of("microwaveTime", "0", "progress", "100", "power", "4")),
                demoDevice("SK-R001", "智能冰箱", "REFRIGERATOR", "OFFLINE", "IDLE", 0,
                        Map.of("fridgeTemp", "6.6", "freezeTemp", "-7.200001", "power", "1200")),
                demoDevice("SK-S001", "智能消毒柜", "STERILIZER", "ONLINE", "IDLE", 0,
                        Map.of("sterilizerTemp", "25", "sterilizerTime", "0", "progress", "0", "power", "4"))
        );
        return db.runInTransaction(() -> {
            db.userDao().insert(owner);
            db.homeDao().insertAll(home);
            db.deviceDao().insertAll(devices);
            return db.userDao().getById(owner.getUserId());
        });
    }

    private static Device demoDevice(String sn, String name, String type, String status,
                                     String mode, long runTime, Map<String, String> data) {
        Device device = new Device(sn, name, type, status, DEMO_HOME_ID, data);
        device.setDeviceMode(mode);
        device.setRunTime(runTime);
        return device;
    }

    public Boolean isExistToken() {
        return userManager.isLogIn();
    }

    public interface LoginCallback {
        void onSuccess();

        void onError(String message);
    }

    public interface ValidateCallback {
        void onVerify(boolean isValid);

        void onFailure(String message);
    }
}
