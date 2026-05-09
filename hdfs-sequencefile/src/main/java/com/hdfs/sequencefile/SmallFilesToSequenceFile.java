package com.hdfs.sequencefile;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.BytesWritable;
import org.apache.hadoop.io.IOUtils;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.Text;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/**
 * 将多个小文件（图片）写入一个SequenceFile
 * 
 * Key: 文件名 (Text)
 * Value: 文件内容 (BytesWritable)
 * 
 * 用法: java SmallFilesToSequenceFile <输入图片文件夹路径> <输出SequenceFile路径>
 * 示例: java SmallFilesToSequenceFile /home/hadoop/images /home/hadoop/output/images.seq
 */
public class SmallFilesToSequenceFile {

    public static void main(String[] args) throws IOException {
        // 参数检查
        if (args.length < 2) {
            System.err.println("用法: SmallFilesToSequenceFile <输入图片文件夹路径> <输出SequenceFile路径>");
            System.err.println("示例: SmallFilesToSequenceFile /home/hadoop/images /home/hadoop/output/images.seq");
            System.exit(1);
        }

        String inputDir = args[0];   // 输入图片文件夹
        String outputFile = args[1]; // 输出SequenceFile文件

        // 检查输入文件夹是否存在
        File inputFolder = new File(inputDir);
        if (!inputFolder.exists() || !inputFolder.isDirectory()) {
            System.err.println("错误: 输入路径不存在或不是文件夹: " + inputDir);
            System.exit(1);
        }

        // 获取文件夹中的所有文件
        File[] files = inputFolder.listFiles();
        if (files == null || files.length == 0) {
            System.err.println("错误: 输入文件夹为空: " + inputDir);
            System.exit(1);
        }

        // Hadoop配置
        Configuration conf = new Configuration();

        // 创建SequenceFile Writer
        // Key: Text (文件名)
        // Value: BytesWritable (文件二进制内容)
        SequenceFile.Writer writer = null;
        Text key = new Text();
        BytesWritable value = new BytesWritable();

        try {
            Path seqFilePath = new Path(outputFile);
            writer = SequenceFile.createWriter(
                    conf,
                    SequenceFile.Writer.file(seqFilePath),
                    SequenceFile.Writer.keyClass(Text.class),
                    SequenceFile.Writer.valueClass(BytesWritable.class),
                    SequenceFile.Writer.compression(SequenceFile.CompressionType.NONE)
            );

            System.out.println("=== 开始将小文件写入SequenceFile ===");
            System.out.println("输入文件夹: " + inputDir);
            System.out.println("输出文件: " + outputFile);
            System.out.println("----------------------------------");

            int count = 0;
            for (File file : files) {
                // 跳过子目录，只处理文件
                if (file.isDirectory()) {
                    continue;
                }

                // 读取文件内容到字节数组
                byte[] fileContent = readFileToBytes(file);

                // 设置Key为文件名
                key.set(file.getName());
                // 设置Value为文件内容
                value.set(fileContent, 0, fileContent.length);

                // 写入SequenceFile
                writer.append(key, value);
                count++;

                System.out.println("已写入文件 [" + count + "]: " + file.getName()
                        + " (大小: " + file.length() + " 字节)");
            }

            System.out.println("----------------------------------");
            System.out.println("=== 写入完成! 共写入 " + count + " 个文件 ===");

        } finally {
            IOUtils.closeStream(writer);
        }
    }

    /**
     * 读取文件内容为字节数组
     */
    private static byte[] readFileToBytes(File file) throws IOException {
        byte[] content = new byte[(int) file.length()];
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
            int offset = 0;
            int bytesRead;
            while (offset < content.length
                    && (bytesRead = fis.read(content, offset, content.length - offset)) != -1) {
                offset += bytesRead;
            }
        } finally {
            if (fis != null) {
                fis.close();
            }
        }
        return content;
    }
}
