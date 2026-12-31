package com.agonylua.smartKitchen.di;

import android.content.Context;

import androidx.room.Room;

import com.agonylua.smartKitchen.database.AppDatabase;
import com.agonylua.smartKitchen.database.OfflineDatabase;
import com.agonylua.smartKitchen.database.dao.DeviceDao;
import com.agonylua.smartKitchen.database.dao.HomeDao;
import com.agonylua.smartKitchen.database.dao.RulesDao;
import com.agonylua.smartKitchen.utils.UserManager;

import javax.inject.Singleton;

import dagger.Lazy;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {

    @Provides
    @Singleton
    public AppDatabase provideAppDatabase(@ApplicationContext Context context) {
        return AppDatabase.getInstance(context);
    }

    @Provides
    @Singleton
    public OfflineDatabase provideOfflineDatabase(@ApplicationContext Context context) {
        return Room.databaseBuilder(context, OfflineDatabase.class, "smartKitchen_offline_db").build();
    }

    // 每个页面创建时按当前会话选择 DAO，切换模式后不复用上次的仓库。
    @Provides
    public DeviceDao provideDeviceDao(AppDatabase database, Lazy<OfflineDatabase> offline, UserManager user) {
        return user.isOfflineMode() ? offline.get().deviceDao() : database.deviceDao();
    }

    @Provides
    public HomeDao provideHomeDao(AppDatabase database, Lazy<OfflineDatabase> offline, UserManager user) {
        return user.isOfflineMode() ? offline.get().homeDao() : database.homeDao();
    }

    @Provides
    public RulesDao provideRulesDao(AppDatabase database, Lazy<OfflineDatabase> offline, UserManager user) {
        return user.isOfflineMode() ? offline.get().rulesDao() : database.rulesDao();
    }
}
