# Smart Kitchen

> 本项目短期内不会维护。阅读文档或使用项目时如有疑问，可以加群，或通过 QQ、微信与我[交流](#交流)。

Smart Kitchen 是一套智能厨房家电管理系统。你可以在 Android App 上管理家庭和设备、切换家电模式、设置自动化规则。Spring Boot 后端负责处理请求和下发指令，ESP32-S3 固件以冰箱为例，演示设备配网、温度上报和模式切换。

---

## 实现功能

### Android App

- **首页**支持扫码绑定设备，通过低功耗蓝牙（BLE）配置 Wi-Fi。可查看冰箱、电饭煲、微波炉、洗碗机和消毒柜的在线状态，调整运行参数或解绑设备。
- **智能**页提供「备餐模式」「离家安全」「饭后清洁」三个一键场景，也可以按时间或设备上报的属性设置联动规则。例如，执行「离家安全」时，冰箱切换到假日模式，其他设备进入待机模式。
- **监控**页展示运行中的设备和近 7 日家庭用电趋势。后端根据设备类型、工作模式和运行时长估算耗电量，图表仅供演示。
- **我的**页面可以修改头像、昵称和密码，管理家庭成员。注册时系统会自动创建家庭，申请加入其他家庭时，户主会通过 WebSocket 收到审批通知。

想先体验界面，可以在启动页选择**离线模式**。无需登录即可浏览示例家庭和五类设备，示例数据独立存储，不会向真实设备发送控制指令。

### ESP32-S3 示例

仓库提供了冰箱固件示例。两路 DHT11 的温度读数分别减去 18 °C 和 30 °C，模拟冷藏室和冷冻室温度。OLED 显示温度、运行模式和连接状态。固件支持标准、速冷、节能和假日模式，升降温逻辑仅更新状态标记，未接入实际制冷设备。

## 技术栈

| 项目 | 主要技术 |
| --- | --- |
| [Android App](./Smart-Kitchen) | Java、XML 布局、MVVM（ViewModel、LiveData、Repository）、Hilt、Room、Retrofit、OkHttp、Eclipse Paho、MPAndroidChart |
| [后端服务](./Smart-Kitchen-Server) | Spring Boot、Spring Security、JWT、Spring Data JPA、MariaDB、Spring Integration MQTT、WebSocket、Easy Rules |
| [硬件固件](./Smart-Kitchen-Hardware) | ESP32-S3、PlatformIO、Arduino（C++）、WiFiProv、PubSubClient、ArduinoJson、U8g2 |

以切换冰箱模式为例，App 调用 `POST /device/control`，后端通过 EMQX 将指令发给对应的设备。冰箱绑定后每 5 秒尝试上报一次温度、模式和运行时长。下表中的 `{sn}` 代表设备序列号。

| MQTT 主题 | 消息方向 | 用途 |
| --- | --- | --- |
| `smartKitchen/devices/{sn}/control` | 后端 → 设备 | 下发模式和温度阈值 |
| `smartKitchen/service/{sn}/update` | 设备 → 后端 | 保存设备数据并触发规则判断 |
| `smartKitchen/application/{sn}/update` | 设备 → App | 更新本地缓存和设备界面 |
| `smartKitchen/status/{sn}` | 设备 → 后端 | 上线通知和离线遗嘱消息 |

## 相关工具版本

- MariaDB：11.8.9
- EMQX：5.8.8
- Gradle：8.14

## 启动项目

以下步骤只启动 **Spring Boot 后端及其依赖**，无需连接开发板或运行 App。示例使用 Bash。

### 1. 准备 MariaDB

使用有建库权限的账号执行以下 SQL，将示例密码换成自己的密码。

```sql
CREATE DATABASE IF NOT EXISTS SmartKitchen CHARACTER SET utf8mb4;
CREATE USER 'smartkitchen'@'127.0.0.1' IDENTIFIED BY '替换为数据库密码';
GRANT ALL PRIVILEGES ON SmartKitchen.* TO 'smartkitchen'@'127.0.0.1';
```

已有数据库账号时，只需确保它对 `SmartKitchen` 库有建表、修改表结构和读写权限。项目配置了 `ddl-auto: update`，首次启动时 Hibernate 会自动创建表。

### 2. 使用 Docker Compose 部署 EMQX 5.8.8

```bash
cd Smart-Kitchen-Server
```

```yaml
services:
  emqx1:
    image: emqx/emqx:5.8.8
    container_name: emqx1
    hostname: emqx1-cluster.emqx.io
    environment:
      - EMQX_NODE__NAME=emqx1@emqx1-cluster.emqx.io
      - EMQX_CLUSTER__DISCOVERY_STRATEGY=static
      - EMQX_CLUSTER__STATIC__SEEDS=emqx1@emqx1-cluster.emqx.io,emqx2@emqx2-cluster.emqx.io,emqx3@emqx3-cluster.emqx.io
    ports:
      - 18083:18083
      - 1883:1883

  emqx2:
    image: emqx/emqx:5.8.8
    container_name: emqx2
    hostname: emqx2-cluster.emqx.io
    environment:
      - EMQX_NODE__NAME=emqx2@emqx2-cluster.emqx.io
      - EMQX_CLUSTER__DISCOVERY_STRATEGY=static
      - EMQX_CLUSTER__STATIC__SEEDS=emqx1@emqx1-cluster.emqx.io,emqx2@emqx2-cluster.emqx.io,emqx3@emqx3-cluster.emqx.io   

  emqx3:
    image: emqx/emqx:5.8.8
    container_name: emqx3
    hostname: emqx3-cluster.emqx.io
    environment:
      - EMQX_NODE__NAME=emqx3@emqx3-cluster.emqx.io
      - EMQX_CLUSTER__DISCOVERY_STRATEGY=static
      - EMQX_CLUSTER__STATIC__SEEDS=emqx1@emqx1-cluster.emqx.io,emqx2@emqx2-cluster.emqx.io,emqx3@emqx3-cluster.emqx.io

networks:
  emqx-net:
    driver: emqx-net
```

```bash
docker compose up -d
```

打开 [EMQX Dashboard](http://127.0.0.1:18083)，首次使用 `admin` / `public` 登录并按提示修改密码。

1. 在「访问控制 → 客户端认证」中创建认证器，选择「Password-Based」和「Built-in Database」，用户标识选择 `username`。
2. 在该认证器的「用户管理」中添加 MQTT 用户 `kitchen_server`，自行设置密码。下一步使用这个账号连接 `1883` 端口。Dashboard 管理员账号仅用于登录控制台。

### 3. 配置并启动后端

在 `Smart-Kitchen-Server` 目录下执行以下命令。将两处密码替换为前面设置的值。环境变量会覆盖 [application.yml](./Smart-Kitchen-Server/src/main/resources/application.yml) 中对应的配置，其余配置保持不变。

```bash
export SPRING_DATASOURCE_URL='jdbc:mariadb://127.0.0.1:3306/SmartKitchen'
export SPRING_DATASOURCE_USERNAME='smartkitchen'
export SPRING_DATASOURCE_PASSWORD='替换为数据库密码'

export MQTT_BROKER='tcp://127.0.0.1:1883'
export MQTT_USERNAME='kitchen_server'
export MQTT_PASSWORD='替换为 MQTT 用户密码'

export JWT_SECRET="$(openssl rand -base64 32)"
export FILE_ACCESS_URL='http://127.0.0.1:1234/avatars/'

sh ./mvnw spring-boot:run
```

后端默认监听 `1234` 端口。日志出现 `Started SmartKitchenApplication` 表示应用已启动，出现 `[MQTT服务] 已连接并准备就绪` 表示后端已成功订阅 MQTT 主题。

首次生成的 `JWT_SECRET` 请妥善保存。需要让已有登录凭证在重启后继续有效时，沿用同一个密钥。停止后端可按 `Ctrl+C`，停止 EMQX 可在同一目录执行 `docker compose down`。

<details>
<summary>可选：App 与硬件联调配置</summary>

假设运行后端和 EMQX 的电脑在局域网中的 IP 为 `192.168.1.10`，请按实际情况替换。
1. **开放 MQTT 端口**。将 Compose 中的 `1883` 映射改为 `192.168.1.10:1883:1883`，重新执行 `docker compose up -d`。管理端口 `18083` 仍保留在本机。
2. **更新后端地址**。将 `MQTT_BROKER` 改为 `tcp://192.168.1.10:1883`，将 `FILE_ACCESS_URL` 改为 `http://192.168.1.10:1234/avatars/`，然后重启后端。
3. **配置 App**。启动页提示「无法连接到服务器」时，长按 Logo，输入 `192.168.1.10:1234`，即可同时更新 HTTP 和 WebSocket 地址。MQTT 地址与账号需单独在 [MqttManager.java](./Smart-Kitchen/app/src/main/java/com/agonylua/smartKitchen/network/MqttManager.java) 中配置。
4. **配置冰箱固件**。在 [mqttConfig.h](./Smart-Kitchen-Hardware/include/mqttConfig.h) 中设置 EMQX 主机、端口和 MQTT 账号。扫码前，后端 `device` 表中要有对应的设备记录。二维码的 `id`、MQTT 主题中的序列号和数据库中的 `device_sn` 均应与 [wifiManager.h](./Smart-Kitchen-Hardware/include/wifiManager.h) 中的 `service_name` 一致，冰箱示例为 `SK-R001`。二维码的 `pop` 也要与该文件中的设置一致。

</details>

## 截图

截图待补充。

## 交流

- `E-mail`：[agonylua@gmail.com](mailto:agonylua@gmail.com)、[3143797485@qq.com](mailto:3143797485@qq.com)
- `QQ`：3143797485
