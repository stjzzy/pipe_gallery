# 管廊巡检安卓应用

基于GB 51354-2019《城市地下综合管廊运行维护及安全技术标准》的安卓应用项目。

## 功能特点

### 核心功能
1. **巡检记录管理**
   - 实时GPS定位记录
   - 结构、设备、管线状态录入
   - 环境参数监测（温度、湿度、有害气体）
   - 异常描述和严重程度分级

2. **拍照取证**
   - 标准拍照（带时间、位置标注）
   - 全景拍照（大范围异常）
   - 细节拍照（局部问题）
   - 离线缓存支持

3. **数据导出**
   - Excel格式（标准报表）
   - PDF格式（带照片的报告）
   - CSV格式（原始数据）
   - 统计分析报告

4. **用户管理**
   - 多角色权限（巡检员、管理员、领导）
   - 数据审核功能
   - 统计分析查看

## 技术架构

### 前端（Android）
- **开发语言**: Kotlin/Java
- **架构**: MVVM模式
- **主要框架**: 
  - Jetpack组件（ViewModel、LiveData）
  - Retrofit（网络请求）
  - Room（本地数据库）
  - CameraX（拍照功能）
  - Maps SDK（地图展示）

### 数据库设计
```
巡检记录表：
- id（唯一标识）
- 巡检员ID
- 巡检时间
- 巡检位置（GPS坐标）
- 巡检项目（JSON格式）
- 异常描述
- 异常照片（多张）
- 严重程度
- 处理状态

用户表：
- 用户ID
- 用户名
- 角色
- 联系方式

任务表：
- 任务ID
- 巡检路线
- 分配人员
- 开始时间
- 结束时间
- 完成状态
```

## 安装和运行

### 步骤1：导入项目
1. 解压 `tunnel_inspection_app.tar.gz` 文件
2. 在Android Studio中打开项目文件夹

### 步骤2：配置Android SDK
1. 确保已安装Android SDK 34或更高版本
2. 配置项目依赖（已在build.gradle中定义）

### 步骤3：添加应用图标
在 `app/src/main/res/mipmap/` 中添加以下文件：
- `ic_launcher.png` - 应用图标
- `ic_launcher_round.png` - 圆形应用图标

### 步骤4：权限配置
应用需要以下权限：
- CAMERA（拍照）
- WRITE_EXTERNAL_STORAGE（存储照片）
- READ_EXTERNAL_STORAGE（读取照片）
- ACCESS_FINE_LOCATION（GPS定位）
- ACCESS_COARSE_LOCATION（粗略定位）

### 步骤5：运行测试
运行模拟器或连接真实设备进行测试：
1. 登录（用户名：inspector，密码：123456）
2. 创建巡检记录
3. 拍照取证
4. 导出数据

## 扩展功能建议

### 第一阶段（基础功能）
1. 用户登录/任务管理
2. 巡检记录录入
3. 拍照功能实现
4. 本地数据存储

### 第二阶段（完整功能）
1. 数据导出功能
2. 地图展示
3. 统计分析
4. 后台同步

### 第三阶段（高级功能）
1. 离线模式优化
2. 语音/视频支持
3. 协同巡检
4. 智能分析集成

## 合规性要求

根据GB 51354-2019标准，应用需要：
1. 符合巡检频率要求（日常/定期/专项）
2. 记录内容完整（结构、设备、管线、环境）
3. 异常分级准确（按标准严重程度）
4. 数据可追溯（时间、位置、人员）

## 项目结构

```
├── settings.gradle
├── build.gradle
├── app/
│   ├── build.gradle (依赖配置)
│   ├── AndroidManifest.xml (应用配置)
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/company/tunnelinspection/
│   │   │   │   ├── MainActivity.kt (主界面)
│   │   │   │   ├── LoginActivity.kt (登录界面)
│   │   │   │   ├── InspectionActivity.kt (巡检记录界面)
│   │   │   │   ├── CameraActivity.kt (拍照功能)
│   │   │   │   ├── ExportActivity.kt (数据导出)
│   │   │   │   ├── TaskListActivity.kt (任务列表)
│   │   │   │   ├── RecordListActivity.kt (记录查看)
│   │   │   │   ├── RecordDetailActivity.kt (记录详情)
│   │   │   │   ├── database/
│   │   │   │   │   ├── entities.kt (数据库实体)
│   │   │   │   │   ├── converters.kt (类型转换器)
│   │   │   │   │   ├── AppDatabase.kt (数据库配置)
│   │   │   │   │   ├── InspectionDao.kt (数据库操作)
│   │   │   │   ├── utils/
│   │   │   │   │   ├── PhotoManager.kt (照片管理)
│   │   │   │   │   ├── ExportManager.kt (导出功能)
│   │   │   │   │   ├── UserManager.kt (用户管理)
│   │   │   ├── res/
│   │   │   │   ├── layout/
│   │   │   │   │   ├── activity_main.xml
│   │   │   │   │   ├── activity_login.xml
│   │   │   │   │   ├── activity_inspection.xml
│   │   │   │   │   ├── activity_camera.xml
│   │   │   │   │   ├── activity_task_list.xml
│   │   │   │   │   ├── activity_record_list.xml
│   │   │   │   │   ├── activity_record_detail.xml
│   │   │   │   │   ├── activity_export.xml
│   │   │   │   ├── values/
│   │   │   │   │   ├── colors.xml
│   │   │   │   │   ├── styles.xml
│   │   │   │   ├── drawable/
│   │   │   │   │   ├── edit_text_background.xml
│   │   │   │   ├── mipmap/
│   │   │   │   │   ├── ic_launcher.png (需要添加)
│   │   │   │   │   ├── ic_launcher_round.png (需要添加)
```

## 已知问题和注意事项

1. **照片存储**: 照片存储在应用的私有目录中
2. **权限处理**: 需要在运行时请求相机和位置权限
3. **离线模式**: 所有数据先存储在本地，网络恢复后可同步
4. **数据安全**: 建议在生产环境中加入数据加密

## 联系方式

如有问题，请联系开发团队。

## 许可证

MIT License