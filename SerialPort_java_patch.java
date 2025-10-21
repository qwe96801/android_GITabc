/*
 * Framework层Java代码修改示例
 * 文件: frameworks/base/core/java/android/serialport/SerialPort.java
 * 或者: packages/apps/SerialPort/src/android/serialport/SerialPort.java
 */

package android.serialport;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class SerialPort {

    private static final String TAG = "SerialPort";

    /*
     * 波特率常量定义
     * 在现有常量后添加256K波特率
     */
    public static final int BAUDRATE_50 = 50;
    public static final int BAUDRATE_75 = 75;
    public static final int BAUDRATE_110 = 110;
    public static final int BAUDRATE_134 = 134;
    public static final int BAUDRATE_150 = 150;
    public static final int BAUDRATE_200 = 200;
    public static final int BAUDRATE_300 = 300;
    public static final int BAUDRATE_600 = 600;
    public static final int BAUDRATE_1200 = 1200;
    public static final int BAUDRATE_1800 = 1800;
    public static final int BAUDRATE_2400 = 2400;
    public static final int BAUDRATE_4800 = 4800;
    public static final int BAUDRATE_9600 = 9600;
    public static final int BAUDRATE_19200 = 19200;
    public static final int BAUDRATE_38400 = 38400;
    public static final int BAUDRATE_57600 = 57600;
    public static final int BAUDRATE_115200 = 115200;
    public static final int BAUDRATE_230400 = 230400;
    // 新增256K波特率常量
    public static final int BAUDRATE_256000 = 256000;
    public static final int BAUDRATE_460800 = 460800;
    public static final int BAUDRATE_500000 = 500000;
    public static final int BAUDRATE_576000 = 576000;
    public static final int BAUDRATE_921600 = 921600;
    public static final int BAUDRATE_1000000 = 1000000;
    public static final int BAUDRATE_1152000 = 1152000;
    public static final int BAUDRATE_1500000 = 1500000;
    public static final int BAUDRATE_2000000 = 2000000;
    public static final int BAUDRATE_2500000 = 2500000;
    public static final int BAUDRATE_3000000 = 3000000;
    public static final int BAUDRATE_3500000 = 3500000;
    public static final int BAUDRATE_4000000 = 4000000;

    /*
     * 支持的波特率数组
     * 添加256000到数组中
     */
    private static final int[] SUPPORTED_BAUDRATES = {
        50, 75, 110, 134, 150, 200, 300, 600, 1200, 1800, 2400, 4800, 9600,
        19200, 38400, 57600, 115200, 230400, 256000, 460800, 500000, 576000,
        921600, 1000000, 1152000, 1500000, 2000000, 2500000, 3000000, 3500000, 4000000
    };

    // Do not remove or rename the field mFd: it is used by native method close();
    private FileDescriptor mFd;
    private FileInputStream mFileInputStream;
    private FileOutputStream mFileOutputStream;

    public SerialPort(File device, int baudrate, int flags) throws SecurityException, IOException {

        /* Check access permission */
        if (!device.canRead() || !device.canWrite()) {
            try {
                /* Missing read/write permission, trying to chmod the file */
                Process su;
                su = Runtime.getRuntime().exec("/system/bin/su");
                String cmd = "chmod 666 " + device.getAbsolutePath() + "\n"
                        + "exit\n";
                su.getOutputStream().write(cmd.getBytes());
                if ((su.waitFor() != 0) || !device.canRead()
                        || !device.canWrite()) {
                    throw new SecurityException();
                }
            } catch (Exception e) {
                e.printStackTrace();
                throw new SecurityException();
            }
        }

        mFd = open(device.getAbsolutePath(), baudrate, flags);
        if (mFd == null) {
            throw new IOException();
        }
        mFileInputStream = new FileInputStream(mFd);
        mFileOutputStream = new FileOutputStream(mFd);
    }

    // Getters and setters
    public FileInputStream getInputStream() {
        return mFileInputStream;
    }

    public FileOutputStream getOutputStream() {
        return mFileOutputStream;
    }

    // JNI
    private native static FileDescriptor open(String path, int baudrate, int flags);
    public native void close();
    static {
        System.loadLibrary("serial_port");
    }

    /**
     * 检查波特率是否支持
     */
    public static boolean isBaudrateSupported(int baudrate) {
        for (int supportedBaudrate : SUPPORTED_BAUDRATES) {
            if (supportedBaudrate == baudrate) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取所有支持的波特率
     */
    public static int[] getSupportedBaudrates() {
        return SUPPORTED_BAUDRATES.clone();
    }
}