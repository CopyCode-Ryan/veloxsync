# 贡献指南

感谢您有兴趣为 VeloxSync 做出贡献！本文档提供参与贡献的指南和说明。

## 目录

- [行为准则](#行为准则)
- [快速开始](#快速开始)
- [开发环境](#开发环境)
- [提交变更](#提交变更)
- [提交 Pull Request](#提交-pull-request)
- [编码规范](#编码规范)

## 行为准则

请阅读并遵守我们的 [行为准则](CODE_OF_CONDUCT.md)。

## 快速开始

1. **Fork 仓库** 到您的 GitHub 账号
2. **克隆仓库** 到本地：
   ```bash
   git clone https://github.com/您的用户名/veloxsync.git
   cd veloxsync
   ```
3. **添加上游仓库**：
   ```bash
   git remote add upstream https://github.com/CopyCode-Ryan/veloxsync.git
   ```

## 开发环境

### 前置要求

- Java 21 或更高版本
- Maven 3.8+
- Node.js 20+（用于前端）
- Git

### 从源码构建

```bash
# 构建后端
mvn clean install -DskipTests

# 构建前端
cd veloxsync-ui
npm install
npm run build
```

### 本地运行

```bash
# 启动服务器
mvn spring-boot:run -pl veloxsync-server

# 访问界面
open http://localhost:8080
```

## 提交变更

1. **创建特性分支**：
   ```bash
   git checkout -b feature/功能名称
   ```

2. **进行修改** 并遵循 [编码规范](#编码规范)

3. **编写测试** 覆盖新功能

4. **运行测试**：
   ```bash
   mvn test
   ```

5. **提交代码**：
   ```bash
   git commit -m "feat: 添加新功能描述"
   ```

### Commit 消息格式

我们遵循 [约定式提交](https://www.conventionalcommits.org/zh-hans/)：

- `feat:` - 新功能
- `fix:` - Bug 修复
- `docs:` - 文档更新
- `style:` - 代码格式（不影响功能）
- `refactor:` - 代码重构
- `test:` - 添加测试
- `chore:` - 维护任务

## 提交 Pull Request

1. **推送分支**：
   ```bash
   git push origin feature/功能名称
   ```

2. **创建 Pull Request**

3. **填写 PR 模板**：
   - 变更描述
   - 相关 Issue
   - 测试情况
   - 截图（如有 UI 变更）

4. **等待审核** - 维护者将审核您的 PR

## 编码规范

### Java

- 合理使用 Java 21 特性
- 遵循标准 Java 命名规范
- 为公共 API 添加 Javadoc
- 确保所有文件包含 Apache 2.0 许可证头

### JavaScript/Vue

- 使用 ES6+ 语法
- 遵循 Vue 3 Composition API 模式
- 统一使用 Naive UI 组件

### 测试

- 为新功能编写单元测试
- 目标代码覆盖率 80%+
- 为关键路径编写集成测试

## 有问题？

欢迎通过以下方式联系我们：
- GitHub Issues: https://github.com/CopyCode-Ryan/veloxsync/issues
- 邮箱: dev@coffers.tech

感谢您的贡献！🎉
