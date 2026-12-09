# MultiWeather  百变天气

一款基于 **Kotlin + MVVM** 的 Android 天气应用：搜索城市、查看实况天气、未来多日预报与生活指数，并根据天气现象动态切换背景与图标。

数据来自[彩云天气开放平台](https://platform.caiyunapp.com/)，网络层使用 Retrofit + Kotlin 协程，UI 层使用 LiveData 驱动。

![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF)
![Architecture](https://img.shields.io/badge/Architecture-MVVM-blue)
![minSdk](https://img.shields.io/badge/minSdk-29-green)
![targetSdk](https://img.shields.io/badge/targetSdk-36-green)
![License](https://img.shields.io/badge/License-Apache%202.0-orange)
![Release](https://img.shields.io/github/v/release/JialeiZhu2003/MultiWeather)

**下载体验**：[v1.0 签名 APK](https://github.com/JialeiZhu2003/MultiWeather/releases/download/v1.0/app-release.apk)（Android 10+，约 12.7 MB）· [Release 说明](https://github.com/JialeiZhu2003/MultiWeather/releases/tag/v1.0)

> **30 秒了解本项目**
>
> - **架构**：UI（Activity / Fragment / ViewModel）→ Repository → 数据源（Retrofit 网络 / SharedPreferences 本地），单向数据流，UI 只观察 LiveData 不碰网络。
> - **项目过程遭遇困难**：彩云免费 Token 的 **QPS = 1**，实况 + 预报两个并发请求必然触发 **HTTP 429**。我在网络层实现了一个**全局 QPS 守卫**（`Mutex` + `delay` + `suspendCoroutine`），把所有请求串行化并保证间隔 ≥ 1.5s，从根上消除了限流错误。详见核心实现1 (1-全局-qps-守卫治理彩云-api-429-限流)。

---

## 项目亮点

| # | 亮点 | 做法 | 收益 |
|---|---|---|---|
| 1 | **全局 API 限流治理** | 网络层统一入口 `Call<T>.await()` 内用 `Mutex.withLock` 串行化，记录 `lastRequestAt` 并用 `delay` 补齐到 1.5s | 并发 / 高频搜索场景下彻底消除 HTTP 429，业务层零感知 |
| 2 | **回调式 API 协程化** | `suspendCoroutine` 把 Retrofit 的 `enqueue` 双回调桥接成挂起函数，失败时携带状态码、URL、服务端错误原文抛出 | 上层用同步写法编排异步请求，异常可被 `try/catch` 统一收敛 |
| 3 | **响应式数据链** | `MutableLiveData` + `switchMap` + `liveData(Dispatchers.IO)` 构建器，`Result<T>` 封装成功 / 失败 | 输入即查询、切换即刷新；旧查询结果不会覆盖新结果；无需手写线程切换与生命周期解绑 |
| 4 | **一个 Fragment 两处复用** | `PlaceFragment` 同时作为搜索首页和天气页抽屉面板，靠宿主类型分流交互逻辑 | 少写一套 UI 与状态管理；抽屉内选城即刷新，无需跳转 Activity |
| 5 | **冷启动直达 + 状态恢复** | `SharedPreferences` + Gson 持久化选中城市；坐标存于 ViewModel | 二次启动跳过搜索页直达天气；旋转屏幕立即恢复上次结果、不丢坐标 |
| 6 | **现代化构建与适配** | Edge-to-Edge + `WindowInsetsCompat` 处理系统栏 insets；Version Catalog 管理依赖；签名信息从 `local.properties` 注入 | 适配 Android 15+ 强制全面屏；密钥不落仓库 |

---
## 界面预览

<p align="center">
  <img src="docs/screenshots/search.png" width="23%" alt="城市搜索" />
  <img src="docs/screenshots/weather.png" width="23%" alt="实况天气与多日预报" />
  <img src="docs/screenshots/drawer.png" width="23%" alt="抽屉内切换城市" />
  <img src="docs/screenshots/refresh.png" width="23%" alt="下拉刷新" />
</p>

<p align="center"><sub>左起：城市搜索 ·下拉刷新 · 抽屉内切换城市 ·  实况天气与多日预报</sub></p>

---

## 功能特性

- **城市搜索**：输入关键词实时联想，展示城市名与详细地址，RecyclerView 列表呈现。
- **实况天气**：当前温度、天气现象、空气质量指数（AQI）。
- **多日预报**：逐日日期、天气图标、天气描述、最低 / 最高温度。
- **生活指数**：感冒风险、穿衣建议、紫外线强度、洗车建议。
- **动态视觉**：22 种天气现象（含昼夜区分）映射到对应图标与全屏背景图。
- **切换城市**：天气页左滑或点击导航按钮唤出抽屉，直接搜索并切换，选中城市自动持久化。
- **下拉刷新**：SwipeRefreshLayout 手动刷新当前城市天气。
- **冷启动直达**：已选过城市则跳过搜索页，直接展示上次城市天气。
- **异常兜底**：网络失败 / 无搜索结果 / 缺少坐标均有 Toast 提示，不会白屏或崩溃。

---

## 技术栈

| 分类 | 选型 | 版本 |
|---|---|---|
| 开发语言 | Kotlin | — |
| 架构模式 | MVVM（ViewModel + LiveData + Repository） | — |
| 异步 | kotlinx-coroutines-core / android | 1.8.1 |
| 网络 | Retrofit + Gson Converter | 2.11.0 |
| 生命周期 | lifecycle-viewmodel-ktx / livedata-ktx | 2.8.7 |
| 视图绑定 | ViewBinding（AGP 内置） | — |
| UI 组件 | RecyclerView 1.3.2、DrawerLayout、SwipeRefreshLayout 1.1.0、Material 1.12.0 | — |
| 本地存储 | SharedPreferences + Gson 序列化 | — |
| 构建 | AGP 9.2.1 / Gradle 9.4.1 / JDK 21 / Version Catalog | — |
| SDK | compileSdk 36 · minSdk 29 · targetSdk 36 | — |

> 说明：本项目使用 **ViewBinding**（非 DataBinding），未引入图片加载库、依赖注入框架与数据库，背景与图标均为本地 drawable 资源。

---

## 架构设计

```
┌─────────────────────────── UI 层 ───────────────────────────┐
│  MainActivity ── PlaceFragment ── PlaceAdapter              │
│  WeatherActivity（DrawerLayout 内复用 PlaceFragment）        │
│         │  observe(Result<T>)              │ 调用           │
│  PlaceViewModel                        WeatherViewModel     │
│  searchLiveData.switchMap{}            locationLiveData     │
│                                          .switchMap{}       │
└──────────────────────────────┬──────────────────────────────┘
                               │ 只依赖 Repository，不感知数据来源
┌──────────────────────────────▼──────────────────────────────┐
│                     Repository（单例）                       │
│  fire(Dispatchers.IO) { ... } → liveData { emit(Result<T>) } │
│  refreshWeather: coroutineScope + async 编排实况 / 预报       │
└───────────────┬─────────────────────────────┬───────────────┘
                │                             │
┌───────────────▼──────────────┐  ┌───────────▼───────────────┐
│  MultiWeatherNetwork（网络） │  │  PlaceDao（本地）          │
│  全局 QPS 守卫 + await()     │  │  SharedPreferences + Gson │
│  PlaceService / WeatherService│  └───────────────────────────┘
│  Retrofit + Gson             │
└──────────────────────────────┘
```

**一次天气刷新的完整数据流**

```
用户下拉 / 抽屉选城
  → WeatherActivity.refreshWeather()
  → WeatherViewModel.locationLiveData.value = Location(lng, lat)
  → switchMap 重建 LiveData，旧数据源自动解绑
  → Repository.refreshWeather() = liveData(Dispatchers.IO) { ... }
  → coroutineScope { async 实况; async 预报 }
  → MultiWeatherNetwork.await()：拿锁 → 补足 1.5s 间隔 → enqueue
  → 回调 resumeWith 唤醒协程 → 组装 Weather(realtime, daily)
  → emit(Result.success(weather))（自动回主线程）
  → Activity observe → showWeatherInfo() 填充三个 include 布局
```

关键点：`liveData {}` 是**冷流**——`refreshWeather()` 只是写入 Location，真正的网络请求要等 Activity 进入 `onStart`、观察者变为 active 后才发起。这天然避免了在 `onCreate` 里发请求却无人接收的浪费。

---

## 核心实现

### 1. 全局 QPS 守卫：治理彩云 API 429 限流

**问题现象**：首屏天气总是加载失败，日志报 `HTTP 429`；但把同一个 URL 贴到浏览器却能正常返回。

**定位过程**：429 是 *Too Many Requests*，不是配额耗尽（控制台剩余调用量充足）。彩云免费版限制 **QPS = 1**，而 `Repository.refreshWeather` 用两个 `async` **并发**发起实况与预报请求，第二个必然撞墙；搜索框逐字符触发同理。浏览器手动访问天然满足间隔 ≥ 1s，所以看起来"接口是好的"。

**方案选择**：只在 Repository 里把两个 `async` 改成串行，能治首屏但治不了搜索。因此把限流下沉到**网络层唯一出口**，让所有请求（天气 + 搜索）都被同一把锁约束，业务代码完全不用改。

```kotlin
// MultiWeatherNetwork.kt
private const val MIN_INTERVAL_MS = 1500L
private val rateLimitMutex = Mutex()
private var lastRequestAt = 0L

private suspend fun <T> Call<T>.await(): T = rateLimitMutex.withLock {
    val wait = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastRequestAt)
    if (wait > 0) delay(wait)          // 挂起等待，不阻塞线程
    lastRequestAt = System.currentTimeMillis()
    suspendCoroutine { continuation -> enqueue(/* 回调里 resumeWith */) }
}
```

**设计要点**

- `Mutex` 而非 `synchronized`：协程拿不到锁时**挂起**而不是阻塞线程，等待期间线程可去干别的活。
- 锁的粒度覆盖"计算等待 + 发请求 + 记录时间戳"整段，避免两个协程同时算出 `wait <= 0` 而一起放行。
- 间隔取 1.5s 而非 1s，为网络抖动与服务端计时口径留余量。
- `lastRequestAt` 在**发出请求前**记录，保证约束的是请求发起频率。

**代价与权衡**：首屏两个请求由并行变串行，加载时间增加约 1.5s；搜索逐字符触发时会排队。这是免费 Token 下的必要取舍，付费 Token 或改用 v2.6 综合接口（一次请求拿全部数据）可从源头解除约束。

代码：[`MultiWeatherNetwork.kt`](app/src/main/java/com/example/multiweather/logic/network/MultiWeatherNetwork.kt)

### 2. Retrofit 回调 → 协程挂起函数

Retrofit 原生 `enqueue` 是回调式的，无法直接用 `try/catch` 收敛异常。这里用 `suspendCoroutine` 做桥接：

```kotlin
suspendCoroutine { continuation ->
    enqueue(object : retrofit2.Callback<T> {
        override fun onResponse(call: Call<T>, response: retrofit2.Response<T>) {
            val body = response.body()
            if (body != null) {
                continuation.resumeWith(Result.success(body))
            } else {
                val errorBody = try { response.errorBody()?.string() } catch (e: Exception) { null }
                Log.e("MultiWeatherNetwork", "HTTP ${response.code()} url=${call.request().url()} error=$errorBody")
                continuation.resumeWith(Result.failure(RuntimeException("code=${response.code()} ...")))
            }
        }
        override fun onFailure(call: Call<T>, t: Throwable) = continuation.resumeWith(Result.failure(t))
    })
}
```

- **流程**：协程挂起 → `enqueue` 把请求丢到后台 → 回调返回 → `resumeWith` 唤醒协程，`await()` 就此返回或抛出。
- **HTTP 非 2xx 也算失败**：Retrofit 的 `onResponse` 在 4xx/5xx 时同样回调，`body()` 为 null。这里显式转成异常，并把**状态码 + 完整 URL + 服务端错误原文**打进日志与异常消息——正是靠这条日志才定位到 429 的真实原因。
- 匿名 `object : Callback<T>` 等价于 Java 匿名内部类，作用是把"两方法回调"接到协程的"续体"上。

代码：[`MultiWeatherNetwork.kt`](app/src/main/java/com/example/multiweather/logic/network/MultiWeatherNetwork.kt) · [`ServiceCreateor.kt`](app/src/main/java/com/example/multiweather/logic/network/ServiceCreateor.kt)

### 3. LiveData + switchMap 响应式数据链

```kotlin
// WeatherViewModel.kt
private val locationLiveData = MutableLiveData<Location>()
val weatherLiveData = locationLiveData.switchMap { Repository.refreshWeather(it.lng, it.lat) }
fun refreshWeather(lng: String, lat: String) { locationLiveData.value = Location(lng, lat) }

// Repository.kt
private fun <T> fire(context: CoroutineContext, block: suspend () -> Result<T>) = liveData(context) {
    val result = try { block() } catch (e: Exception) { Result.failure(e) }
    emit(result)
}
```

- **`switchMap` 而非 `map`**：`map` 只做同步值转换；`switchMap` 在源值变化时**重建下游 LiveData 并解绑旧数据源**，因此快速连续切换城市时，过期查询的结果不会再发射到 UI，规避了竞态。
- **`liveData(Dispatchers.IO) {}`**：构建器自带挂起能力，块内可直接调用 suspend 函数，无需手动 `launch` / `withContext`；`emit` 会自动切回主线程通知观察者。
- **`Result<T>` 统一成败**：UI 侧 `getOrNull()` 取数据、`exceptionOrNull()` 取异常，一个 observe 分支处理完两种情况。
- **生命周期安全**：`observe(this)` / `observe(viewLifecycleOwner)` 自动在 DESTROYED 时解绑，杜绝内存泄漏与崩溃回调。

代码：[`WeatherViewModel.kt`](app/src/main/java/com/example/multiweather/ui/weather/WeatherViewModel.kt) · [`PlaceViewModel.kt`](app/src/main/java/com/example/multiweather/ui/place/PlaceViewModel.kt) · [`Repository.kt`](app/src/main/java/com/example/multiweather/logic/Repository.kt)

### 4. 抽屉内复用 PlaceFragment 切换城市

`PlaceFragment` 被两个宿主使用：`MainActivity` 中是搜索首页，`WeatherActivity` 中是 `layout_gravity="start"` 的抽屉面板。交互逻辑按宿主类型分流：

```kotlin
// PlaceAdapter.kt —— 点击搜索结果
if (fragment.activity is WeatherActivity) {
    val weatherActivity = fragment.activity as WeatherActivity
    weatherActivity.findViewById<DrawerLayout>(R.id.drawerLayout).closeDrawers()
    weatherActivity.viewModel.locationLng = place.location.lng
    weatherActivity.viewModel.locationLat = place.location.lat
    weatherActivity.viewModel.placeName = place.name
    weatherActivity.refreshWeather()          // 原地刷新，不跳转
} else {
    // MainActivity 中：带坐标跳转天气页并 finish 自己
}
fragment.viewModel.savePlace(place)           // 两条分支都要持久化
```

配套细节：

- 导航按钮 `binding.now.navButton` 调 `openDrawer(GravityCompat.START)`；`START` 与 XML 里的 `layout_gravity="start"` 是同一套相对方向语义，支持 RTL 镜像。
- `DrawerLayout.DrawerListener.onDrawerClosed` 里通过 `InputMethodManager.hideSoftInputFromWindow(drawerView.windowToken, ...)` 收起软键盘——抽屉内的搜索框会拉起键盘，关闭抽屉时若不主动收，键盘会残留在天气页上。
- `binding` 是 Activity 的 private 字段，跨类不可见，因此这里用 `findViewById<DrawerLayout>(R.id.drawerLayout)` 拿抽屉容器。

**踩过的坑（已修复）**：`PlaceFragment` 里有"已存过城市就自动跳天气页"的冷启动逻辑。把它嵌进天气页抽屉后，这段逻辑在**抽屉 Fragment 创建时**就会触发 → 启动新的 `WeatherActivity` 并 finish 当前 → 新页面又创建抽屉 → **无限重启死循环**。修复方式是给该分支加上宿主判定 `activity is MainActivity`，让自动跳转只发生在搜索首页。

代码：[`PlaceAdapter.kt`](app/src/main/java/com/example/multiweather/ui/place/PlaceAdapter.kt) · [`PlaceFragment.kt`](app/src/main/java/com/example/multiweather/ui/place/PlaceFragment.kt) · [`WeatherActivity.kt`](app/src/main/java/com/example/multiweather/ui/weather/WeatherActivity.kt)

### 5. 本地持久化与冷启动直达

```kotlin
// PlaceDao.kt
fun savePlace(place: Place) = sharedPreferences().edit { putString("place", Gson().toJson(place)) }
fun isPlaceSaved(): Boolean = sharedPreferences().contains("place")
```

- 选中城市以 JSON 存入 `SharedPreferences`，二次启动 `isPlaceSaved()` 为真则直接带坐标跳天气页。
- 存取是毫秒级内存 / 磁盘操作，不额外切 IO 线程。
- 经纬度与城市名保存在 **ViewModel** 而非 Activity 字段，配合 `if (viewModel.locationLng.isEmpty())` 才读 Intent 的写法，旋转屏幕重建时不会重复取参、也不会丢失抽屉里切换后的新坐标。

代码：[`PlaceDao.kt`](app/src/main/java/com/example/multiweather/logic/dao/PlaceDao.kt)

### 6. 天气现象 → UI 资源映射

彩云返回的 `skycon` 是英文枚举（如 `PARTLY_CLOUDY_DAY`）。用一张不可变 Map 把它映射到「中文描述 + 图标 + 背景图」三元组，UI 层只调 `getSky(skycon)`：

```kotlin
class Sky(val info: String, val icon: Int, val bg: Int)
private val sky = mapOf(
    "CLEAR_DAY" to Sky("晴", R.drawable.ic_clear_day, R.drawable.bg_clear_day),
    "LIGHT_RAIN" to Sky("小雨", R.drawable.ic_light_rain, R.drawable.bg_rain),
    // ... 共 22 种，含昼夜区分
)
fun getSky(skycon: String): Sky = sky[skycon] ?: sky["CLEAR_DAY"]!!
```

未知枚举兜底为晴天，避免服务端新增天气类型时崩溃。

代码：[`Sky.kt`](app/src/main/java/com/example/multiweather/logic/model/Sky.kt)

---

## 目录结构

```
app/src/main/java/com/example/multiweather/
├── MainActivity.kt                  # 搜索首页宿主
├── MultiWeatherApplication.kt       # 全局 Context 与 API Token
├── logic/
│   ├── Repository.kt                # 仓库层：liveData 封装 + 请求编排
│   ├── dao/PlaceDao.kt              # SharedPreferences 持久化
│   ├── model/                       # 数据模型
│   │   ├── PlaceResponse.kt         # 城市搜索响应（含 Place / Location）
│   │   ├── RealtimeResponse.kt      # 实况响应
│   │   ├── DailyResponse.kt         # 逐日预报 + 生活指数响应
│   │   ├── Weather.kt               # 实况 + 预报的聚合模型
│   │   └── Sky.kt                   # skycon → 中文 / 图标 / 背景 映射
│   └── network/
│       ├── ServiceCreateor.kt       # Retrofit 单例 + 泛型 reified 工厂
│       ├── PlaceService.kt          # 城市搜索接口
│       ├── WeatherService.kt        # 实况 / 逐日接口
│       └── MultiWeatherNetwork.kt   # 全局 QPS 守卫 + 协程化 await()
└── ui/
    ├── place/                       # 搜索：Fragment / ViewModel / Adapter
    └── weather/                     # 天气：Activity / ViewModel

app/src/main/res/layout/
├── activity_main.xml · fragment_place.xml · place_item.xml
├── activity_weather.xml             # DrawerLayout + SwipeRefreshLayout + ScrollView
├── now.xml · forecast.xml · forecast_item.xml · life_index.xml
```

---

## 快速开始

### 环境要求

- Android Studio（Ladybug 或更新版本，需支持 AGP 9.2.1）
- JDK 21（可直接用 Android Studio 内置 JBR）
- Gradle 9.4.1（仓库自带 wrapper，无需本地安装）
- Android 10（API 29）及以上的真机或模拟器

### 步骤

```bash
git clone https://github.com/JialeiZhu2003/MultiWeather.git
cd MultiWeather
```

**1）配置 API Token**

源码中为开发者自有 Token；克隆后请替换为你自己申请的 Token，否则将消耗作者额度

```kotlin
const val TOKEN = "你自己的 Token"
```

**2）配置 `local.properties`**

该文件已被 `.gitignore` 忽略，clone 后需要自行创建。除 Android Studio 自动生成的 `sdk.dir` 外，还需补充签名信息（构建脚本在配置阶段就会读取，缺失会导致同步失败）：

```properties
sdk.dir=/你的/Android/Sdk
KEY_PATH=/你的/keystore.jks
KEY_PASS=你的_keystore_密码
ALIAS_NAME=你的_alias
ALIAS_PASS=你的_alias_密码
```

> 只想跑 debug 不打包 release 的话，`KEY_PATH` 填一个占位路径即可让 Gradle 同步通过，其余三项可留空。

**3）运行**

用 Android Studio 打开项目，等待 Gradle 同步完成后直接 Run `app`；或命令行：

```bash
./gradlew :app:assembleDebug
```

---

## 相比书中示例的自主扩展

本项目以《第一行代码 Android（第 3 版）》书末实战项目「百变天气」为骨架，以下为独立完成的扩展与问题修复：

| 扩展项 | 说明 |
|---|---|
| **全局 QPS 守卫** | 书中未处理限流。自主定位 429 根因（QPS=1 而非配额耗尽），在网络层用 `Mutex` + `delay` 实现全局串行化与最小间隔约束 |
| **网络失败诊断日志** | 显式区分 `body() == null` 的 HTTP 错误分支，打印状态码、完整 URL 与服务端错误原文，并写入异常消息 |
| **Edge-to-Edge 适配** | `enableEdgeToEdge()` + `ViewCompat.setOnApplyWindowInsetsListener` 处理系统栏 insets，适配 Android 15+ 强制全面屏 |
| **抽屉内切换城市** | 复用 `PlaceFragment` 作为抽屉面板，按宿主类型分流交互；修复由此引发的 Fragment 自动跳转死循环 |
| **抽屉关闭收起键盘** | `DrawerListener.onDrawerClosed` 中调用 `InputMethodManager` 主动收起软键盘 |
| **缺参兜底** | 坐标为空时不发请求，Toast 提示后 finish，避免无效请求与空数据渲染 |
| **签名信息隔离** | keystore 路径与密码从 `local.properties` 注入，`.gitignore` 排除 `local.properties` / `*.jks` / `*.keystore`，密钥不进版本库 |
| **构建现代化** | AGP 9.2.1 / Gradle 9.4.1 / JDK 21 / compileSdk 36 / Version Catalog 统一依赖版本 |

---

## 已知限制与后续优化

诚实记录当前的取舍，也是下一步的迭代方向：

- **首屏耗时增加**：QPS 守卫让实况与预报串行，首屏多等约 1.5s。→ 改用彩云 **v2.6 综合接口**，一次请求拿回实况 + 预报 + 生活指数，从源头减少请求数。
- **搜索逐字符触发会排队**：每敲一个字都发一次请求，在 1.5s 间隔下有明显延迟。→ 加 **debounce 防抖**（`Flow.debounce`）或改为回车 / 搜索按钮触发。
- **协程取消不会中断底层请求**：`suspendCoroutine` 未注册 `invokeOnCancellation`，`switchMap` 解绑旧数据源后 OkHttp 请求仍会跑完（只是结果不再影响 UI）。→ 换用 `suspendCancellableCoroutine` 并在取消时 `call.cancel()`。
- **Token 硬编码在源码中**：→ 改为 `buildConfigField` 从 `local.properties` 注入，与签名信息一致。
- **仅持久化一个城市**：`SharedPreferences` 只存最后选中的城市。→ 引入 Room 支持多城市收藏与列表管理。
- **构建脚本对缺失签名配置不够健壮**：`local.properties` 缺 `KEY_PATH` 时 Gradle 同步会失败。→ 加空值判断，未配置时跳过 `signingConfigs`。
- **无自动化测试**：→ 为 `Repository` 与限流逻辑补 JUnit + 协程测试（`runTest` + 虚拟时间可验证间隔约束）。

---


## License

本项目基于 [Apache License 2.0](LICENSE) 开源。
