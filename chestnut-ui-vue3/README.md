# ChestnutCMS Vue3 前端项目

![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)
![Vue](https://img.shields.io/badge/Vue-3.5.16-brightgreen)
![Vite](https://img.shields.io/badge/Vite-6.3.5-purple)
![Element Plus](https://img.shields.io/badge/Element%20Plus-2.11.4-orange)

**ChestnutCMS（栗子内容管理系统）** 是一个基于 Vue 3 + Element Plus 构建的现代化内容管理系统前端项目。它提供了完整的网站内容管理、用户管理、系统监控等功能，是企业级网站管理平台的理想选择。

## 🌟 功能特性

### 🎯 核心功能模块

#### 📱 CMS内容管理
- **栏目管理**：树形栏目结构、栏目权限控制、栏目扩展属性
- **内容管理**：富文本编辑器（支持UEditorPlus、Quill、Markdown）、内容发布流程
- **站点管理**：多站点支持、站点模板配置、站点权限管理
- **模板管理**：模板选择与编辑、自定义页面组件
- **资源管理**：文件上传、图片裁剪、视频管理

#### 👥 系统管理
- **用户管理**：用户CRUD、权限分配、角色管理
- **部门管理**：树形部门结构管理
- **菜单管理**：系统菜单动态配置
- **字典管理**：系统字典数据维护
- **参数配置**：系统运行参数设置
- **安全配置**：支持微信、飞书等第三方登录

#### 📊 系统监控
- **服务器监控**：CPU、内存、磁盘使用率实时监控
- **缓存监控**：Redis缓存信息查看与管理
- **在线用户**：在线用户列表与会话管理
- **定时任务**：定时任务配置与执行监控
- **操作日志**：系统操作日志记录与查询

#### 🛠️ 开发工具
- **代码生成**：根据数据库表自动生成前后端代码
- **表单构建器**：拖拽式表单设计工具
- **Groovy脚本**：动态脚本管理

#### 📈 统计分析
- **内容统计**：按栏目、用户统计内容发布情况
- **访问统计**：百度统计集成、访问来源分析
- **搜索统计**：搜索词统计与分析

### 🎨 技术特点
- **现代化前端架构**：Vue 3 + Vite + Pinia + TypeScript
- **响应式设计**：适配桌面端和移动端
- **国际化支持**：多语言界面（中文、英文）
- **丰富的UI组件**：基于Element Plus的现代化UI组件库
- **可视化图表**：集成ECharts图表库
- **富文本编辑器**：支持UEditorPlus、Quill、Mavon Editor
- **文件上传**：支持分片上传、断点续传

## 🚀 快速开始

### 环境要求
- Node.js >= 18.0.0
- npm >= 9.0.0 或 yarn >= 1.22.0

### 安装依赖

```bash
# 进入项目目录
cd chestnut-ui-vue3

# 使用国内镜像安装依赖（推荐）
npm i --registry=https://registry.npmmirror.com

# 或使用yarn
yarn install
```

### 开发环境运行

```bash
# 启动开发服务器
npm run dev

# 或使用yarn
yarn dev
```

启动成功后，访问地址：http://localhost:89

### 构建部署

```bash
# 构建测试环境
npm run build:stage

# 构建生产环境
npm run build:prod

# 预览构建结果
npm run preview
```

## ⚙️ 环境配置

项目支持多种环境配置：

### 开发环境 (.env.development)
```bash
# 页面标题
VITE_APP_TITLE = 'ChestnutCMS'

# 开发环境API地址
VITE_APP_BASE_API = '/dev-api'

# 访问路径
VITE_APP_PATH = '/admin/'
```

### 生产环境 (.env.production)
```bash
# 页面标题
VITE_APP_TITLE = 'ChestnutCMS'

# 生产环境API地址
VITE_APP_BASE_API = '/prod-api'

# 访问路径
VITE_APP_PATH = '/'
```

### 后端接口配置
在 `vite.config.js` 中配置后端接口地址：
```javascript
const baseUrl = 'http://localhost:9080' // 后端接口地址
```

## 📁 项目结构

```
chestnut-ui-vue3/
├── src/
│   ├── api/              # 接口请求层
│   ├── assets/           # 静态资源
│   ├── components/       # 公共组件
│   ├── views/           # 页面组件
│   │   ├── cms/         # CMS内容管理模块
│   │   ├── system/      # 系统管理模块
│   │   ├── monitor/     # 系统监控模块
│   │   ├── tool/        # 开发工具模块
│   │   └── ...
│   ├── router/          # 路由配置
│   ├── store/           # 状态管理
│   ├── utils/           # 工具函数
│   └── ...
├── public/              # 公共资源
├── vite/               # Vite插件配置
├── index.html          # 入口HTML
├── vite.config.js      # Vite配置
└── package.json        # 项目依赖
```

## 🔧 技术栈

- **前端框架**：Vue 3.5.16
- **构建工具**：Vite 6.3.5
- **UI框架**：Element Plus 2.11.4
- **状态管理**：Pinia 3.0.2
- **路由管理**：Vue Router 4.5.1
- **HTTP客户端**：Axios 1.9.0
- **国际化**：Vue I18n
- **图表库**：ECharts 5.6.0
- **富文本编辑器**：UEditorPlus、@vueup/vue-quill、mavon-editor
- **代码编辑器**：CodeMirror
- **文件上传**：simple-uploader.js

## 📄 许可证

本项目采用双重许可证：

- **主要许可证**：Apache License 2.0 (在 package.json 中声明)
- **LICENSE文件**：MIT License (来自RuoYi项目)

## 🔗 相关链接

- **官方网站**：https://1000mz.com
- **GitHub仓库**：https://github.com/liweiyi/ChestnutCMS
- **作者**：兮玥 (190785909@qq.com)

## 🤝 贡献指南

欢迎提交 Issue 和 Pull Request 来改进项目！

1. Fork 本仓库
2. 创建功能分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 开启一个 Pull Request

## ❓ 常见问题

### Q: 启动时遇到端口被占用怎么办？
A: 修改 `vite.config.js` 中的 `server.port` 配置。

### Q: 如何修改API地址？
A: 修改 `vite.config.js` 中的 `baseUrl` 变量。

### Q: 如何添加新的页面？
A: 在 `src/views` 目录下创建新的Vue组件，并在 `src/router` 中配置路由。

### Q: 如何修改主题样式？
A: 通过修改 `src/assets/styles` 中的样式文件或使用Element Plus的主题配置。

## 📞 技术支持

如有问题或建议，请通过以下方式联系：

- **邮箱**：190785909@qq.com
- **GitHub Issues**：https://github.com/liweiyi/ChestnutCMS/issues

---

**Copyright © 2022-2025 ChestnutCMS (1000mz.com) All Rights Reserved.**