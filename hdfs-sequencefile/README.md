# HDFS SequenceFile 实验 - 使用SequenceFile实现多个小文件的存储

## 一、实验背景

HDFS针对大数据文件设计，处理小文件效率低。SequenceFile是Hadoop提供的一种二进制文件格式，
由一系列的Key-Value键值对组成，适合将大量小文件合并存储，减少NameNode的内存压力。

## 二、项目结构

```
hdfs-sequencefile/
├── pom.xml                          # Maven配置文件
├── README.md                        # 本说明文件
└── src/
    └── main/
        └── java/
            └── com/hdfs/sequencefile/
                ├── SmallFilesToSequenceFile.java   # 写文件：图片文件夹 → SequenceFile
                └── SequenceFileToSmallFiles.java   # 读文件：SequenceFile → 图片文件夹
```

## 三、开发环境要求

| 组件 | 版本 |
|------|------|
| IDE | IntelliJ IDEA |
| JDK | 1.8 |
| Hadoop | 2.9.2 |
| 构建工具 | Maven |

## 四、详细操作步骤

### 步骤1：IntelliJ IDEA 创建Maven项目

1. 打开 IntelliJ IDEA → `File` → `New` → `Project`
2. 选择 `Maven`，勾选 `Create from archetype`（也可不勾选）
3. 填写项目信息：
   - GroupId: `com.hdfs.sequencefile`
   - ArtifactId: `hdfs-sequencefile`
   - Version: `1.0-SNAPSHOT`
4. 点击 `Finish` 创建项目

### 步骤2：配置 pom.xml

将项目中的 `pom.xml` 替换为本项目提供的 `pom.xml`，其中关键依赖：
- `hadoop-common` 2.9.2
- `hadoop-hdfs` 2.9.2
- `hadoop-client` 2.9.2

右键 `pom.xml` → `Maven` → `Reimport` 下载依赖。

### 步骤3：创建Java源文件

在 `src/main/java/` 下创建包 `com.hdfs.sequencefile`，将以下两个Java文件放入：
- `SmallFilesToSequenceFile.java`
- `SequenceFileToSmallFiles.java`

### 步骤4：准备测试图片

准备100张图片（任意格式：jpg/png/bmp等），放入一个文件夹中，例如：
```
D:\images\        (Windows)
/home/hadoop/images/   (Linux)
```

> **提示**: 如果没有100张图片，可以用以下Python脚本批量生成测试图片：
> ```python
> from PIL import Image
> import os
> 
> output_dir = "images"
> os.makedirs(output_dir, exist_ok=True)
> 
> for i in range(1, 101):
>     img = Image.new('RGB', (100, 100), color=(i*2 % 256, i*3 % 256, i*5 % 256))
>     img.save(os.path.join(output_dir, f"image_{i:03d}.png"))
> 
> print("已生成100张测试图片")
> ```

### 步骤5：运行"写文件"程序 (SmallFilesToSequenceFile)

#### 方法A：在 IntelliJ IDEA 中运行

1. 打开 `SmallFilesToSequenceFile.java`
2. 点击 `Run` → `Edit Configurations`
3. 添加 `Application` 配置：
   - Main class: `com.hdfs.sequencefile.SmallFilesToSequenceFile`
   - Program arguments: `D:\images D:\output\images.seq`
4. 点击运行

#### 方法B：命令行运行

```bash
# 编译项目
mvn clean package

# 运行写文件程序
java -cp target/hdfs-sequencefile-1.0-SNAPSHOT.jar:target/dependency/* \
    com.hdfs.sequencefile.SmallFilesToSequenceFile \
    /home/hadoop/images \
    /home/hadoop/output/images.seq
```

**预期输出：**
```
=== 开始将小文件写入SequenceFile ===
输入文件夹: /home/hadoop/images
输出文件: /home/hadoop/output/images.seq
----------------------------------
已写入文件 [1]: image_001.png (大小: 305 字节)
已写入文件 [2]: image_002.png (大小: 305 字节)
...
已写入文件 [100]: image_100.png (大小: 305 字节)
----------------------------------
=== 写入完成! 共写入 100 个文件 ===
```

### 步骤6：运行"读文件"程序 (SequenceFileToSmallFiles)

#### 方法A：在 IntelliJ IDEA 中运行

1. 打开 `SequenceFileToSmallFiles.java`
2. 点击 `Run` → `Edit Configurations`
3. 添加 `Application` 配置：
   - Main class: `com.hdfs.sequencefile.SequenceFileToSmallFiles`
   - Program arguments: `D:\output\images.seq D:\output_images`
4. 点击运行

#### 方法B：命令行运行

```bash
java -cp target/hdfs-sequencefile-1.0-SNAPSHOT.jar:target/dependency/* \
    com.hdfs.sequencefile.SequenceFileToSmallFiles \
    /home/hadoop/output/images.seq \
    /home/hadoop/output_images
```

**预期输出：**
```
=== 开始从SequenceFile读取并还原文件 ===
输入文件: /home/hadoop/output/images.seq
输出文件夹: /home/hadoop/output_images
----------------------------------
已还原文件 [1]: image_001.png (大小: 305 字节)
已还原文件 [2]: image_002.png (大小: 305 字节)
...
已还原文件 [100]: image_100.png (大小: 305 字节)
----------------------------------
=== 读取完成! 共还原 100 个文件 ===
```

### 步骤7：验证结果

对比输入和输出的图片：
```bash
# Linux下可使用md5sum验证文件一致性
md5sum /home/hadoop/images/* > input_md5.txt
md5sum /home/hadoop/output_images/* > output_md5.txt
diff input_md5.txt output_md5.txt
```

如果没有差异输出，说明文件还原完全一致。

## 五、程序设计说明

### 写文件流程 (SmallFilesToSequenceFile)

```
输入图片文件夹
    │
    ├── image_001.png
    ├── image_002.png
    ├── ...
    └── image_100.png
         │
         ▼
┌─────────────────────────────────┐
│ SequenceFile Writer             │
│                                 │
│ Key = 文件名 (Text)             │
│ Value = 文件二进制内容           │
│        (BytesWritable)          │
└─────────────────────────────────┘
         │
         ▼
    输出: images.seq (SequenceFile格式)
```

### 读文件流程 (SequenceFileToSmallFiles)

```
    输入: images.seq (SequenceFile格式)
         │
         ▼
┌─────────────────────────────────┐
│ SequenceFile Reader             │
│                                 │
│ 逐条读取 Key-Value             │
│ Key → 还原为文件名              │
│ Value → 还原为文件内容           │
└─────────────────────────────────┘
         │
         ▼
输出图片文件夹
    ├── image_001.png
    ├── image_002.png
    ├── ...
    └── image_100.png
```

## 六、SequenceFile 原理说明

SequenceFile 是 Hadoop 中的一种平面文件(flat file)，由二进制的 Key-Value 对组成。

**优势：**
1. **解决小文件问题**：将大量小文件合并为一个大文件，减少 NameNode 内存开销
2. **支持压缩**：支持 NONE、RECORD、BLOCK 三种压缩方式
3. **支持分片**：可以作为 MapReduce 的输入格式，支持数据切分
4. **可排序可合并**：支持按 Key 排序和合并操作

**文件结构：**
```
Header → Record → Record → Record → ... → Sync → Record → ...
```
- Header: 包含 Key/Value 类名、压缩信息、元数据等
- Record: 一对 Key-Value 数据
- Sync: 同步标记，用于数据恢复和分片定位

## 七、打包提交

1. 将项目文件夹压缩为：`学号_姓名_HDFS.rar`
2. 包含内容：
   - 源代码（整个Maven项目）
   - 运行截图（写入和读取的控制台输出截图）
