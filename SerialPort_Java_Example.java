package android.serialport;

import android.util.Log;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Android串口通信类
 * 支持256000波特率
 * 适用于Android 12
 * 
 * 使用示例:
 * SerialPort sp = new SerialPort("/dev/ttyS0", 256000);
 * InputStream in = sp.getInputStream();
 * OutputStream out = sp.getOutputStream();
 */
public class SerialPort {

    private static final String TAG = "SerialPort";

    /**
     * 支持的波特率常量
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
    public static final int BAUDRATE_256000 = 256000;  // ★★★ 新增256K波特率 ★★★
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

    // 常用波特率数组，供选择使用
    public static final int[] COMMON_BAUDRATES = {
        BAUDRATE_9600,
        BAUDRATE_19200,
        BAUDRATE_38400,
        BAUDRATE_57600,
        BAUDRATE_115200,
        BAUDRATE_230400,
        BAUDRATE_256000,  // 包含256K
        BAUDRATE_460800,
        BAUDRATE_921600
    };

    /*
     * 不要移除或重命名这个字段
     */
    private FileDescriptor mFd;
    private FileInputStream mFileInputStream;
    private FileOutputStream mFileOutputStream;

    /**
     * 构造函数
     * 
     * @param device   串口设备文件，如 new File("/dev/ttyS0")
     * @param baudrate 波特率，如 256000
     * @param flags    打开标志，通常传0
     * @throws SecurityException 无权限访问设备
     * @throws IOException       打开设备失败
     */
    public SerialPort(File device, int baudrate, int flags) 
            throws SecurityException, IOException {
        
        Log.i(TAG, "Opening serial port: " + device.getAbsolutePath() + 
              " at " + baudrate + " baud");

        /* 检查设备文件是否存在 */
        if (!device.exists()) {
            Log.e(TAG, "Device not found: " + device.getAbsolutePath());
            throw new IOException("Device not found: " + device.getAbsolutePath());
        }

        /* 检查读写权限 */
        if (!device.canRead() || !device.canWrite()) {
            try {
                Log.w(TAG, "No permission, trying to chmod 666");
                /* 尝试修改权限 */
                Process su = Runtime.getRuntime().exec("/system/bin/su");
                String cmd = "chmod 666 " + device.getAbsolutePath() + "\n" + "exit\n";
                su.getOutputStream().write(cmd.getBytes());
                
                if ((su.waitFor() != 0) || !device.canRead() || !device.canWrite()) {
                    Log.e(TAG, "Cannot set permission on " + device.getAbsolutePath());
                    throw new SecurityException("Cannot access device: " + 
                                              device.getAbsolutePath());
                }
                Log.i(TAG, "Permission set successfully");
            } catch (Exception e) {
                e.printStackTrace();
                throw new SecurityException("Cannot access device: " + 
                                          device.getAbsolutePath());
            }
        }

        /* 通过JNI打开串口 */
        mFd = open(device.getAbsolutePath(), baudrate, flags);
        if (mFd == null) {
            Log.e(TAG, "Native open() returned null");
            throw new IOException("Cannot open serial port");
        }

        /* 创建输入输出流 */
        mFileInputStream = new FileInputStream(mFd);
        mFileOutputStream = new FileOutputStream(mFd);
        
        Log.i(TAG, "Serial port opened successfully");
    }

    /**
     * 简化的构造函数
     * 
     * @param path     串口设备路径字符串，如 "/dev/ttyS0"
     * @param baudrate 波特率
     * @throws SecurityException 无权限访问设备
     * @throws IOException       打开设备失败
     */
    public SerialPort(String path, int baudrate) 
            throws SecurityException, IOException {
        this(new File(path), baudrate, 0);
    }

    /**
     * 获取输入流
     * 
     * @return 用于读取串口数据的InputStream
     */
    public InputStream getInputStream() {
        return mFileInputStream;
    }

    /**
     * 获取输出流
     * 
     * @return 用于写入串口数据的OutputStream
     */
    public OutputStream getOutputStream() {
        return mFileOutputStream;
    }

    /**
     * 关闭串口
     */
    public void close() {
        Log.i(TAG, "Closing serial port");
        
        try {
            if (mFileInputStream != null) {
                mFileInputStream.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        try {
            if (mFileOutputStream != null) {
                mFileOutputStream.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        // 调用native层关闭
        if (mFd != null) {
            closeNative();
        }
    }

    /**
     * 检查波特率是否有效
     * 
     * @param baudrate 要检查的波特率
     * @return true如果波特率有效
     */
    public static boolean isValidBaudrate(int baudrate) {
        for (int rate : COMMON_BAUDRATES) {
            if (rate == baudrate) {
                return true;
            }
        }
        // 也可以是其他标准值
        return baudrate > 0;
    }

    /**
     * 获取串口设备列表（需要根据实际硬件调整）
     * 
     * @return 可用的串口设备文件数组
     */
    public static String[] getSerialPorts() {
        String[] devices = {
            "/dev/ttyS0",
            "/dev/ttyS1",
            "/dev/ttyS2",
            "/dev/ttyS3",
            "/dev/ttyUSB0",
            "/dev/ttyUSB1",
            "/dev/ttyUSB2",
            "/dev/ttyUSB3",
            "/dev/ttyACM0",
            "/dev/ttyACM1"
        };
        
        // 过滤存在的设备
        java.util.ArrayList<String> available = new java.util.ArrayList<>();
        for (String device : devices) {
            if (new File(device).exists()) {
                available.add(device);
            }
        }
        
        return available.toArray(new String[0]);
    }

    // ========== JNI Native Methods ==========

    /**
     * 打开串口设备（Native方法）
     * 在C/C++层实现
     * 
     * @param path     设备路径
     * @param baudrate 波特率
     * @param flags    打开标志
     * @return FileDescriptor对象
     */
    private native static FileDescriptor open(String path, int baudrate, int flags);

    /**
     * 关闭串口设备（Native方法）
     */
    private native void closeNative();

    /**
     * 加载JNI库
     */
    static {
        try {
            System.loadLibrary("serial_port");
            Log.i(TAG, "Native library loaded successfully");
        } catch (UnsatisfiedLinkError e) {
            Log.e(TAG, "Failed to load native library: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
