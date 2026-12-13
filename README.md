拷贝 [sonar-pmd-plugin](https://github.com/jensgerdes/sonar-pmd/tree/master)

添加对阿里p3c的支持

## 本分支：升级 PMD 6.55 + 支持 Java 25（Sonar 支持范围不变）

本分支基于原始代码（`caowenliang/sonar-pmd-p3c`，commit `9dcbc7a`），**仅**升级 PMD 引擎并补齐 Java 版本映射，**所有 SonarQube 兼容配置保持原样不变**（仍按 `sonar-plugin-api 7.7` 编译、`sonarQubeMinVersion 6.6`、`requirePlugins java:4.15.0.12310`、Java 8 编译目标）。

| 项目 | 原值 | 本分支 |
|---|---|---|
| PMD | 6.15.0 | 6.55.0（p3c 2.1.x 规则绑定 PMD 6 API，不能升到 PMD 7） |
| Max. supported Java Version | 11 | 25（21~25 降级映射到 PMD 6.55 支持的最高语法 20） |
| p3c-pmd | 2.1.0 | 2.1.0（版本不变，仅排除其自带的 PMD 6.15 传递依赖） |
| ASM（插件私有依赖） | 9.4（PMD 6.55 传递） | 9.9.1（可读取 Java 25 / class major 69；修复扫描 JDK 21 项目时类型解析报 `Unsupported class file major version 65`） |
| RuleContext 源文件 API | `setSourceCodeFilename(String)`（PMD 6.15 有效） | `setSourceCodeFile(File)`（PMD 6.55 废弃前者并置空实现；配合 `PmdViolationRecorder` 用绝对路径匹配，修复违规写回时报 `Missing scheme`） |
| SonarQube 兼容配置 | `sonar-plugin-api 7.7` / min 6.6 / Java 8 | **不变** |

> ASM 是插件私有运行时依赖（打包进 `META-INF/lib`，由插件 classloader 隔离加载），升级它不改变任何 SonarQube 扩展点或兼容配置，`sonar.version` / `sonarQubeMinVersion` / `requirePlugins` 等保持原样。ASM 9.x 核心 API 二进制兼容 PMD 6.55 所依赖的 9.4。

### SonarQube 支持范围（Max. SonarQube Version）

原始代码的 Sonar 支持配置未改动，其实际可运行范围如下：

- **Min. SonarQube Version：6.6**（pom 中 `sonarQubeMinVersion`）。
- **Max. SonarQube Version：9.9 LTS（9.9.x）**。依据：本插件依赖的 `ProfileExporter` / `ProfileImporter` / `RulesProfile` / `JavaResourceLocator` 等 API 在 SonarQube 9.9（Plugin API 9.14）中仍存在，可正常加载；从 SonarQube 10.x 起这些 API 被移除，插件将无法加载。若需 10.x/26.x，请使用对应的适配分支。

# SonarQube PMD Plugin [![Maven Central](https://maven-badges.herokuapp.com/maven-central/org.sonarsource.pmd/sonar-pmd-plugin/badge.svg)](https://maven-badges.herokuapp.com/maven-central/org.sonarsource.pmd/sonar-pmd-plugin) [![Build Status](https://api.travis-ci.org/jensgerdes/sonar-pmd.svg?branch=master)](https://travis-ci.org/jensgerdes/sonar-pmd) [![SonarStatus](https://sonarcloud.io/api/project_badges/measure?project=org.sonarsource.pmd%3Asonar-pmd-plugin&metric=alert_status)](https://sonarcloud.io/dashboard?id=org.sonarsource.pmd%3Asonar-pmd-plugin) [![SonarStatus](https://sonarcloud.io/api/project_badges/measure?project=org.sonarsource.pmd%3Asonar-pmd-plugin&metric=coverage)](https://sonarcloud.io/dashboard?id=org.sonarsource.pmd%3Asonar-pmd-plugin)
Sonar-PMD is a plugin that provides coding rules from [PMD](https://pmd.github.io/).

## Description / Features
PMD Plugin|2.0|2.1|2.2|2.3|2.4.1|2.5|2.6|3.0.0|3.1.x|3.2.x (本分支)
-------|---|---|---|---|---|---|---|---|---|---
PMD|4.3|4.3|5.1.1|5.2.1|5.3.1|5.4.0|5.4.2|5.4.2|6.9.0|6.55.0
Max. supported Java Version | |  |  |  |  | 1.7 | 1.8 | 1.8 | 11 | 25 (21~25 → 20)
Min. SonarQube Version |  |  |  |  |  | 4.5.4 | 4.5.4 | 6.6 | 6.6 | 6.6
Max. SonarQube Version | |  |  |  |  | | | | | 9.9 LTS

A majority of the PMD rules have been rewritten in the Java plugin. Rewritten rules are marked "Deprecated" in the PMD plugin, but a [concise summary of replaced rules](http://dist.sonarsource.com/reports/coverage/pmd.html) is available.

## Usage
In the quality profile, activate some rules from PMD and run an analysis on your project.
Set the sonar.java.source property to tell PMD which version of Java your source code complies to. The default value is 1.6. 

Possible values: 
- 1.4
- 1.5 or 5 
- 1.6 or 6 
- 1.7 or 7 
- 1.8 or 8
- 9
- 10
- 11
- 12 ... 20 (PMD 6.55 原生语法)
- 21 ... 25 (降级按 Java 20 语法分析)

### 关于 Java 21~25 的支持说明

本分支声明 `sonar.java.source` 最高可设为 `25`，需理解其实现边界：

- p3c-pmd 2.1.x 规则基于 **PMD 6 API**，不能升级到 PMD 7；而 PMD 6.55 内置的 Java 语法解析器最高只注册到 **Java 20**（实测 `21`~`25` 均返回 null）。
- 因此当 `sonar.java.source` 设为 `21`~`25` 时，`PmdTemplate` 会**降级映射到 Java 20** 的 PMD 语法树来分析，避免 PMD 抛出 `Unsupported Java version for PMD` 而跳过整个文件，保证规则扫描照常进行。
- 后果：Java 21+ 新语法（如 record patterns 等）PMD 20 语法树可能无法完全解析；语法层面检查仍由 SonarQube 服务端的 SonarJava 插件覆盖，本插件只负责 PMD/P3C 规则检测，二者互补。

## Rules on test
PMD tool provides some rules that can check the code of JUnit tests. Please note that these rules (and only these rules) will be applied only on the test files of your project.

## License
Licensed under the [GNU Lesser General Public License, Version 3.0](https://github.com/jensgerdes/sonar-pmd/blob/master/LICENSE.md)

