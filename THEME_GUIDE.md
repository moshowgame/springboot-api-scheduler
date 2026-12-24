# 主题系统说明（THEME GUIDE）

> 本文档介绍 API Scheduler 的视觉主题：七套主题清单、切换方式、主题白名单校验、
> 暗夜深色模式适配方式，以及如何新增一套主题。

## 1. 功能概览

项目内置 **7 套视觉主题**，用户可在导航栏（登录页在右上角）通过下拉选择器随时切换，
偏好保存在浏览器 `localStorage` 的 `theme` 键中，刷新与下次访问依然生效。

| 主题键（`data-theme`） | 名称 | 风格特点 | 主色 / 背景色 |
|---|---|---|---|
| `modern`（默认） | 🖥️ 现代化 | 紫色渐变导航、圆角卡片、柔和阴影 | `#6366f1` / `#f8fafc` |
| `minimal` | ◻️ 极简风 | 黑白灰、细边框、弱阴影、低圆角 | `#18181b` / `#fafafa` |
| `ocean` | 🌊 海洋蓝 | 深海蓝渐变导航、浅蓝背景、蓝色系组件 | `#0284c7` / `#f0f9ff` |
| `emerald` | 💎 翡翠绿 | 墨绿渐变导航、薄荷绿背景、绿色系组件 | `#059669` / `#ecfdf5` |
| `sunset` | 🌇 落日橙 | 橙红渐变导航、暖米色背景、橙色系组件 | `#ea580c` / `#fff7ed` |
| `midnight` | 🌙 暗夜 | **全站深色模式**，深蓝黑底、亮色文字、深色组件 | `#60a5fa` / `#0b1220` |
| `mario` | 🍄 马里奥像素风 | 复古像素字体、像素双边框、红黄砖块导航条 | `#e52521` / `#f5f5dc` |

所有主题共享同一套组件结构与 CSS 变量；每套主题还定义了导航栏文字、下拉控件、表格表头、
悬停色、圆角、阴影、字体等变量，因此按钮、表格、表单、模态框、分页、下拉菜单、Toast、
Cron 助手、任务链节点等组件都会随主题一起变化。

## 2. 切换主题

### 使用方式

1. 登录后在页面顶部导航栏右侧找到 **🎨 主题下拉框**（登录页在右上角）。
2. 展开下拉框，选择目标主题（现代化 / 极简风 / 海洋蓝 / 翡翠绿 / 落日橙 / 暗夜 / 马里奥）。
3. 页面立即切换，无需刷新；偏好写入 `localStorage.theme`。

> 早期版本使用一排主题按钮，主题增多后会占用导航空间；现已统一改为原生 `<select>` 下拉选择器
> （`.theme-select`），更省空间，也支持键盘操作与读屏器。

### 主题白名单与回退

`layout.html` 的 `<head>` 内联脚本在页面渲染前执行主题预加载，并维护一份**主题白名单**：

```js
var THEMES = ['modern', 'minimal', 'ocean', 'emerald', 'sunset', 'midnight', 'mario'];
var DEFAULT_THEME = 'modern';
function normalizeTheme(value) {
    return THEMES.indexOf(value) !== -1 ? value : DEFAULT_THEME;
}
```

- `localStorage.theme` 只能是白名单中的 7 个键之一；任何其他值（拼写错误、旧主题名、被篡改的值、空字符串）都会自动回退为默认主题 `modern`，并回写 `localStorage`。
- `localStorage` 不可用（隐私模式、被禁用）时使用默认主题，不影响页面使用。
- 下拉选择器中的七个 `<option value="...">` 必须与白名单完全一致；切换时也会再次经过 `normalizeTheme()` 校验，防止通过控制台注入非法值。
- 主题切换逻辑统一由 `Alpine.store('theme')` 的 `set(t)` 完成：校验 → 更新 store → 写入 `localStorage` → 应用 `data-theme` / `data-bs-theme`。

### 预加载与防闪烁

`<head>` 中的脚本在 CSS 之后、`<body>` 渲染之前读取 `localStorage` 并设置：

```html
<html data-theme="modern" data-bs-theme="light">
```

- `data-theme`：7 套主题的 CSS 变量入口（`themes.css` 中的 `:root[data-theme="..."]`）。
- `data-bs-theme`：仅在 `midnight` 主题下为 `dark`，其余主题为 `light`，用于启用 Bootstrap 5.3 的原生深色组件变量与深色原生控件（`color-scheme: dark`）。

## 3. 暗夜主题（全站深色模式）

`midnight` 不只是换一套主色，而是覆盖全站的深色模式，适配以下组件：

| 组件 | 深色适配方式 |
|---|---|
| 页面 / 卡片 / 导航栏 | `--bg-primary: #0b1220`、`--bg-card: #151f33`、导航栏 `#0d1628` + 描边；卡片、卡片头尾全部走变量 |
| 表格 | 表头 `--table-head-bg: #111a2e`、边框 `--border-color`、悬停 `--table-hover-bg`，Bootstrap 5.3 深色表格变量同步生效 |
| 表单 | `.form-control` / `.form-select` 使用 `--bg-input: #0f172a`，文字、占位符、禁用态、聚焦光圈均为深色配色；`color-scheme: dark` 让日期选择器等原生控件同样变暗 |
| 模态框 | `.modal-content` 使用 `--bg-card` 与 `--border-color`，`modal-backdrop` 加深，头部/底部边框跟随主题 |
| 分页 | 完整覆盖 Bootstrap 5.3 `--bs-pagination-*` 变量：深色底、描边、当前页主题色、禁用态 |
| 下拉菜单 | `.dropdown-menu` / `.dropdown-item` 使用主题变量，悬停为 `--bg-hover` |
| 提示与 Toast | Bootstrap 深色语义色变量 + 自定义 `.app-toast`，深色背景下仍有足够对比度 |
| 日志 / 响应体 `<pre>` | `pre.bg-light` 被覆盖为 `--bg-secondary` / `--bg-input`，不再出现刺眼的浅色大块 |
| 徽章 / 按钮 | 语义色徽章强制保证文字对比度；`btn-outline-secondary`、`btn-outline-light` 等外侧按钮在深色下使用亮色文字与描边 |

实现上采用"双层变量"：`themes.css` 既定义自有变量（`--bg-card`、`--text-primary` 等），
也桥接 Bootstrap 5.3 的 CSS 变量（`--bs-body-bg`、`--bs-modal-bg`、`--bs-dropdown-bg`、`--bs-pagination-*` 等），
因此 Bootstrap 原生组件与自定义组件会同步切换，无需为每个组件写一套 `[data-theme="midnight"]` 规则。
仅对少量 Bootstrap `!important` 颜色（如 `.bg-light`、语义徽章）做显式覆盖。

## 4. 技术实现

- 主题变量定义在 `src/main/resources/static/css/themes.css`：
  - `:root, :root[data-theme="modern"]` 为默认主题（同时也是未设置 `data-theme` 时的兜底）；
  - 其余主题为 `:root[data-theme="minimal|ocean|emerald|sunset|midnight|mario"]`。
- 通用组件样式只引用变量（颜色、圆角、阴影、字体、导航栏配色、表格悬停色、聚焦光圈），
  主题专属外观（马里奥像素边框/字体、极简风去阴影、海洋/翡翠/落日背景光晕）通过少量 `[data-theme="..."]` 规则补充。
- `layout.html` 负责：
  1. `<head>` 主题白名单预加载脚本（设置 `data-theme` 与 `data-bs-theme`）；
  2. `themeSwitcher` 片段：下拉选择器，`$store.theme.set($event.target.value)`；
  3. `scripts` 片段：`Alpine.store('theme')`（含白名单校验）、全局 Toast、HTMX 进度条等。
- 本项目样式引用带版本参数 `themes.css(v=3.1)`，修改样式后请递增版本号，避免浏览器使用旧缓存。
- 前端依赖通过 CDN 引入最新稳定版：Bootstrap 5.3.9、htmx 2.0.11、Alpine.js 3.17.6。
- 马里奥像素字体 `Press Start 2P` 已自托管在 `static/fonts/press-start-2p-latin.woff2`（SIL OFL），
  通过 `themes.css` 的 `@font-face` 引入，不依赖 Google Fonts，离线 / 内网环境可用。
- 站点 favicon 使用内联 SVG data URI，不产生额外的 404 请求。

## 5. 文件结构

```
src/main/resources/
├── static/css/
│   └── themes.css              # 七套主题变量 + Bootstrap 变量桥接 + 全部组件样式
├── static/fonts/
│   └── press-start-2p-latin.woff2  # 马里奥主题自托管像素字体
└── templates/
    ├── layout.html             # head(title) 主题预加载、themeSwitcher 下拉、navbar、scripts 主题 store
    ├── login.html              # 登录页右上角同样提供主题下拉
    └── ...                     # 其余页面无需单独处理主题
```

## 6. 新增主题 Checklist

如需添加第八套主题（示例键 `aurora`）：

1. **在 `themes.css` 中添加变量定义**（建议复制一套现有主题后逐项调整）：

```css
:root[data-theme="aurora"] {
    --primary-color: #0f766e;
    --primary-hover: #115e59;
    --primary-rgb: 15, 118, 110;
    --secondary-color: #14b8a6;
    --success-color: #16a34a;
    --warning-color: #d97706;
    --danger-color: #dc2626;
    --info-color: #0284c7;

    --bg-primary: #f0fdfa;
    --bg-secondary: #ccfbf1;
    --bg-card: #ffffff;
    --bg-input: #ffffff;
    --bg-hover: #ccfbf1;

    --text-primary: #134e4a;
    --text-secondary: #115e59;
    --text-muted: #5b8a83;

    --border-color: #99f6e4;
    --border-strong: #5eead4;
    --shadow-sm: 0 1px 2px rgba(19, 78, 74, 0.06);
    --shadow: 0 4px 12px rgba(19, 78, 74, 0.08);
    --shadow-lg: 0 12px 28px rgba(19, 78, 74, 0.14);

    --gradient-primary: linear-gradient(135deg, #134e4a 0%, #0f766e 60%, #14b8a6 100%);
    --gradient-success: linear-gradient(135deg, #16a34a 0%, #4ade80 100%);

    --nav-bg: linear-gradient(135deg, #134e4a 0%, #0f766e 60%, #14b8a6 100%);
    --nav-text: #ffffff;
    --nav-text-muted: rgba(255, 255, 255, 0.82);
    --nav-text-hover: #ffffff;
    --nav-border: none;
    --nav-shadow: 0 8px 22px rgba(15, 118, 110, 0.25);
    --nav-hover-bg: rgba(255, 255, 255, 0.14);
    --nav-active-bg: rgba(255, 255, 255, 0.22);
    --nav-control-bg: rgba(255, 255, 255, 0.16);
    --nav-control-border: rgba(255, 255, 255, 0.32);
    --nav-control-color: #ffffff;
    --nav-toggler-filter: none;

    --radius-sm: 8px;
    --radius: 10px;
    --radius-lg: 14px;
    --font-body: 'Segoe UI', 'PingFang SC', 'Microsoft YaHei', sans-serif;

    --table-head-bg: #ccfbf1;
    --table-hover-bg: rgba(20, 184, 166, 0.09);
    --focus-ring: rgba(15, 118, 110, 0.2);
}
```

2. **加入 `layout.html` 的主题白名单**（`<head>` 预加载脚本与下拉选项两处）：

```js
var THEMES = ['modern', 'minimal', 'ocean', 'emerald', 'sunset', 'midnight', 'mario', 'aurora'];
```

```html
<option value="aurora">🌌 极光</option>
```

3. **如需深色主题**：在 `applyTheme()` 中把它加入 `data-bs-theme="dark"` 的判断；
   一般浅色主题无需改动（默认 `light`）。

4. **可选**：为个别组件补充 `[data-theme="aurora"]` 专属规则（圆角、边框、字体等），
   并在文末的 `@media` / 响应式部分确认移动端表现。

5. **递增版本号**：`layout.html` 中 `themes.css(v=3.1)` 改为新版本，刷新验证。

6. 更新本文档的主题清单与 `README.md`。

## 7. 效果预览

数据统计页 —— 现代化主题：

![现代化主题数据统计](.review/dashboard-modern.png)

数据统计页 —— 马里奥像素风主题：

![马里奥主题数据统计](.review/dashboard-mario.png)

任务管理页 —— 马里奥像素风主题（像素字体下的表格与按钮样式）：

![马里奥主题任务管理](.review/tasks-mario.png)

登录页 —— 两种主题对比：

<p>
  <img src=".review/login-modern.png" alt="现代化主题登录页" width="49%">
  <img src=".review/login-mario.png" alt="马里奥主题登录页" width="49%">
</p>

五套新主题效果（导航栏右侧为新的主题下拉选择器）：

| 极简风 | 海洋蓝 | 翡翠绿 |
|---|---|---|
| ![极简风数据统计](.review/dashboard-minimal.png) | ![海洋蓝数据统计](.review/dashboard-ocean.png) | ![翡翠绿数据统计](.review/dashboard-emerald.png) |

| 落日橙 | 暗夜（全站深色） | 暗夜 - 执行日志详情 |
|---|---|---|
| ![落日橙数据统计](.review/dashboard-sunset.png) | ![暗夜数据统计](.review/dashboard-midnight.png) | ![暗夜执行日志详情](.review/logs-midnight.png) |

暗夜主题任务管理（搜索筛选、批量操作栏、操作下拉菜单与深色表格）：

![暗夜任务管理](.review/tasks-midnight.png)

暗夜主题任务链：

![暗夜任务链](.review/chains-midnight.png)

暗夜主题环境变量页（变量值始终显示为掩码）：

![暗夜环境变量](.review/env-midnight.png)

## 8. 注意事项

- 主题切换实时生效，无需刷新页面；所有 Bootstrap 组件与自定义组件（卡片、表格、分页、模态框、下拉菜单、Cron 助手、任务链）都会随主题更新。
- 主题键区分大小写，必须与白名单中的字符串完全一致。
- `localStorage` 中的非法值会被静默修正为 `modern`，并回写 `localStorage.theme`。
- 暗夜主题依赖 `data-bs-theme="dark"` 启用 Bootstrap 深色变量；若新增深色主题，请同步在预加载脚本中设置该属性。
- 移动端已适配全部主题：主题下拉框在窄屏下自动收窄，马里奥主题允许导航栏折行以避免像素字体撑破视口。
- 遵循 `prefers-reduced-motion`：系统开启"减少动态效果"时，过渡与动画会被关闭。
