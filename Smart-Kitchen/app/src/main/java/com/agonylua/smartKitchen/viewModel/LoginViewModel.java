package com.agonylua.smartKitchen.viewModel;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.agonylua.smartKitchen.model.User;
import com.agonylua.smartKitchen.repository.LoginRepository;
import com.agonylua.smartKitchen.utils.ThreadPoolUtils;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class LoginViewModel extends ViewModel {
    private static final String TAG = "LoginViewModel";
    private LoginRepository repository;
    private final MutableLiveData<Boolean> loginResult = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    public final MutableLiveData<String> account = new MutableLiveData<>("");
    public final MutableLiveData<String> nickname = new MutableLiveData<>("");
    public final MutableLiveData<String> password = new MutableLiveData<>("");
    public final MutableLiveData<String> confirmPassword = new MutableLiveData<>("");
    private final MutableLiveData<User> offlineUser = new MutableLiveData<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean started;
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> registerSuccess = new MutableLiveData<>(false);

    @Inject
    public LoginViewModel(LoginRepository repository) {
        this.repository = repository;
    }

    public void login(String username, String password) {
        ThreadPoolUtils.getInstance().executeDelay(() -> {
            repository.login(username, password, new LoginRepository.LoginCallback() {
                @Override
                public void onSuccess() {
                    loginResult.postValue(true);
                }

                @Override
                public void onError(String message) {
                    errorMessage.postValue(message);
                }

            });

        }, 2000);
    }

    public void startSplash() {
        if (started) return;
        started = true;
        mainHandler.postDelayed(this::checkConnection, 3000);
    }

    private void checkConnection() {
        repository.validateNetwork(new LoginRepository.ValidateCallback() {
            @Override
            public void onVerify(boolean reachable) {
                mainHandler.post(() -> {
                    // 检查期间可以选择离线模式，忽略随后返回的网络结果。
                    if (Boolean.TRUE.equals(isLoading.getValue())) return;
                    if (!reachable) {
                        errorMessage.setValue("无法连接到服务器");
                        return;
                    }
                    isLoading.setValue(true);
                    repository.tokenValidate(new LoginRepository.ValidateCallback() {
                        @Override
                        public void onVerify(boolean valid) {
                            loginResult.setValue(valid);
                        }

                        @Override
                        public void onFailure(String message) {
                            errorMessage.setValue(message);
                            isLoading.setValue(false);
                        }
                    });
                });
            }

            @Override
            public void onFailure(String message) {
                onVerify(false);
            }
        });
    }

    public void register(String reqUserName, String reqNickname, String reqPassword) {
        isLoading.setValue(true);
        errorMessage.setValue("");

        ThreadPoolUtils.getInstance().executeDelay(() -> {
            isLoading.postValue(false);
            repository.register(reqUserName, reqNickname, reqPassword, new LoginRepository.LoginCallback() {
                @Override
                public void onSuccess() {
                    registerSuccess.postValue(true);
                }

                @Override
                public void onError(String message) {
                    errorMessage.postValue(message);
                    registerSuccess.postValue(false);
                }
            });
        }, 2000);
    }

    public void retryConnection() {
        if (errorMessage.getValue() == null || Boolean.TRUE.equals(isLoading.getValue())) return;
        errorMessage.setValue(null);
        checkConnection();
    }

    public void offlineMode() {
        if (Boolean.TRUE.equals(isLoading.getValue())) return;
        mainHandler.removeCallbacksAndMessages(null);
        isLoading.setValue(true);
        errorMessage.setValue(null);
        ThreadPoolUtils.getInstance().execute(() -> {
            try {
                offlineUser.postValue(repository.offlineData());
            } catch (RuntimeException e) {
                Log.e(TAG, "初始化离线数据失败", e);
                errorMessage.postValue("示例数据加载失败，请重试");
                isLoading.postValue(false);
            }
        });
    }

    @Override
    protected void onCleared() {
        mainHandler.removeCallbacksAndMessages(null);
    }

    public void clearErrorMessage() {
        errorMessage.setValue(null);
    }

    public void clearLoginResult() {
        loginResult.setValue(null);
    }

    // Getters for LiveData
    public MutableLiveData<Boolean> getLoginResult() {
        return loginResult;
    }

    public MutableLiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<User> getOfflineUser() {
        return offlineUser;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<Boolean> getRegisterSuccess() {
        return registerSuccess;
    }
}