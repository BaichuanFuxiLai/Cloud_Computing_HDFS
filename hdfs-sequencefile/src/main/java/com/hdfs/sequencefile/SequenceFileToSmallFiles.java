package com.hdfs.sequencefile;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.BytesWritable;
import org.apache.hadoop.io.IOUtils;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.Text;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * 从SequenceFile中读取并还原所有小文件（图片）
 * 
 * Key: 文件名 (Text)
 * Value: 文件内容 (BytesWritable)
 * 
 * 用法: java SequenceFileToSmallFiles <输入SequenceFile路径> <输出文件夹路径>
 * 示例: java SequenceFileToSmallFiles /home/hadoop/output/images.seq /home/hadoop/output_images
 */
public class SequenceFileToSmallFiles {

    public static void main(String[] args) throws IOException {
        // 参数检查
        if (args.length < 2) {
            System.err.println("用法: SequenceFileToSmallFiles <输入SequenceFile路径> <输出文件夹路径>");
            System.err.println("示例: SequenceFileToSmallFiles /home/hadoop/output/images.seq /home/hadoop/output_images");
            System.exit(1);
        }

        String inputFile = args[0];  // 输入SequenceFile文件
        String outputDir = args[1];  // 输出文件夹

        // 创建输出文件夹（如果不存在）
        File outputFolder = new File(outputDir);
        if (!outputFolder.exists()) {
            outputFolder.mkdirs();
            System.out.println("已创建输出文件夹: " + outputDir);
        }

        // Hadoop配置
        Configuration conf = new Configuration();

        // 创建SequenceFile Reader
        SequenceFile.Reader reader = null;
        Text key = new Text();
        BytesWritable value = new BytesWritable();

        try {
            Path seqFilePath = new Path(inputFile);
            reader = new SequenceFile.Reader(
                    conf,
                    SequenceFile.Reader.file(seqFilePath)
            );

            System.out.println("=== 开始从SequenceFile读取并还原文件 ===");
            System.out.println("输入文件: " + inputFile);
            System.out.println("输出文件夹: " + outputDir);
            System.out.println("----------------------------------");

            int count = 0;
            // 逐条读取SequenceFile中的记录
            while (reader.next(key, value)) {
                String fileName = key.toString();
                byte[] fileContent = value.getBytes();
                int fileLength = value.getLength();

                // 将文件内容写出到本地文件
                File outputFile = new File(outputFolder, fileName);
                writeFile(outputFile, fileContent, fileLength);
                count++;

                System.out.println("已还原文件 [" + count + "]: " + fileName
                        + " (大小: " + fileLength + " 字节)");
            }

            System.out.println("----------------------------------");
            System.out.println("=== 读取完成! 共还原 " + count + " 个文件 ===");

        } finally {
            IOUtils.closeStream(reader);
        }
    }

    /**
     * 将字节数组写入文件
     */
    private static void writeFile(File file, byte[] content, int length) throws IOException {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(file);
            fos.write(content, 0, length);
            fos.flush();
        } finally {
            if (fos != null) {
                fos.close();
            }
        }
    }
}
