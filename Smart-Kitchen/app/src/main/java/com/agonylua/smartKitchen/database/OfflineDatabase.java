package com.agonylua.smartKitchen.database;

import androidx.room.Dao;
import androidx.room.Database;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.agonylua.smartKitchen.database.dao.DeviceDao;
import com.agonylua.smartKitchen.database.dao.HomeDao;
import com.agonylua.smartKitchen.database.dao.RulesDao;
import com.agonylua.smartKitchen.database.entity.Device;
import com.agonylua.smartKitchen.database.entity.Home;
import com.agonylua.smartKitchen.database.entity.Rules;
import com.agonylua.smartKitchen.model.User;

// 示例设备使用真实的序列号，独立存储以免覆盖已登录家庭的缓存。
@Database(entities = {User.class, Home.class, Device.class, Rules.class}, version = 1, exportSchema = false)
@TypeConverters(DataConverter.class)
public abstract class OfflineDatabase extends RoomDatabase {
    public abstract UserDao userDao();
    public abstract HomeDao homeDao();
    public abstract DeviceDao deviceDao();
    public abstract RulesDao rulesDao();

    @Dao
    public interface UserDao {
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        void insert(User user);

        @Query("SELECT * FROM users WHERE userId = :userId")
        User getById(String userId);
    }
}
