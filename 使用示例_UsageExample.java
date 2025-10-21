package com.example.serialportdemo;

import android.serialport.SerialPort;
import android.os.Bundle;
import android.app.Activity;
import android.util.Log;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Android串口256K波特率使用示例
 */
public class SerialPortDemoActivity extends Activity {

    private static final String TAG = "SerialPortDemo";
    
    private SerialPort mSerialPort;
    private InputStream mInputStream;
    private OutputStream mOutputStream;
    private ReadThread mReadThread;
    private TextView mTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        mTextView = new TextView(this);
        setContentView(mTextView);
        
        // 打开串口
        openSerialPort();
        
        // 启动读取线程
        startReadThread();
        
        // 发送测试数据
        sendData("Hello Serial Port at 256000 baud!\n");
    }

    /**
     * 打开串口 - 使用256K波特率
     */
    private void openSerialPort() {
        try {
            // 方式1: 使用常量
            mSerialPort = new SerialPort("/dev/ttyS0", SerialPort.BAUDRATE_256000);
            
            // 方式2: 直接使用数值
            // mSerialPort = new SerialPort("/dev/ttyS0", 256000);
            
            mInputStream = mSerialPort.getInputStream();
            mOutputStream = mSerialPort.getOutputStream();
            
            Log.i(TAG, "Serial port opened at 256000 baud");
            updateUI("串口已打开: 256000波特率\n");
            
        } catch (SecurityException e) {
            Log.e(TAG, "Security exception", e);
            updateUI("错误: 无权限访问串口\n" + e.getMessage());
        } catch (IOException e) {
            Log.e(TAG, "IOException", e);
            updateUI("错误: 无法打开串口\n" + e.getMessage());
        }
    }

    /**
     * 启动读取线程
     */
    private void startReadThread() {
        mReadThread = new ReadThread();
        mReadThread.start();
    }

    /**
     * 发送数据
     */
    private void sendData(String data) {
        if (mOutputStream != null) {
            try {
                mOutputStream.write(data.getBytes());
                mOutputStream.flush();
                Log.d(TAG, "Sent: " + data);
            } catch (IOException e) {
                Log.e(TAG, "Error sending data", e);
            }
        }
    }

    /**
     * 发送字节数组
     */
    private void sendBytes(byte[] data) {
        if (mOutputStream != null) {
            try {
                mOutputStream.write(data);
                mOutputStream.flush();
                Log.d(TAG, "Sent " + data.length + " bytes");
            } catch (IOException e) {
                Log.e(TAG, "Error sending bytes", e);
            }
        }
    }

    /**
     * 读取线程
     */
    private class ReadThread extends Thread {
        @Override
        public void run() {
            byte[] buffer = new byte[1024];
            int size;

            while (!isInterrupted() && mInputStream != null) {
                try {
                    size = mInputStream.read(buffer);
                    if (size > 0) {
                        final String data = new String(buffer, 0, size);
                        Log.d(TAG, "Received: " + data);
                        
                        // 更新UI
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                updateUI("接收: " + data + "\n");
                            }
                        });
                    }
                } catch (IOException e) {
                    Log.e(TAG, "Error reading data", e);
                    return;
                }
            }
        }
    }

    /**
     * 更新UI显示
     */
    private void updateUI(final String text) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                mTextView.append(text);
            }
        });
    }

    @Override
    protected void onDestroy() {
        // 停止读取线程
        if (mReadThread != null) {
            mReadThread.interrupt();
        }
        
        // 关闭串口
        if (mSerialPort != null) {
            mSerialPort.close();
            mSerialPort = null;
        }
        
        super.onDestroy();
    }
}

/**
 * ========================================
 * 更多使用示例
 * ========================================
 */
class MoreExamples {
    
    /**
     * 示例1: 基本读写
     */
    public static void example1_BasicReadWrite() {
        try {
            // 打开串口
            SerialPort serialPort = new SerialPort("/dev/ttyS0", 256000);
            InputStream in = serialPort.getInputStream();
            OutputStream out = serialPort.getOutputStream();
            
            // 写入数据
            String message = "Hello World";
            out.write(message.getBytes());
            out.flush();
            
            // 读取数据
            byte[] buffer = new byte[128];
            int len = in.read(buffer);
            String received = new String(buffer, 0, len);
            
            System.out.println("Received: " + received);
            
            // 关闭
            serialPort.close();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 示例2: 发送十六进制数据
     */
    public static void example2_SendHexData() {
        try {
            SerialPort serialPort = new SerialPort("/dev/ttyS1", 256000);
            OutputStream out = serialPort.getOutputStream();
            
            // 发送十六进制数据: AA 55 01 02 03 BB
            byte[] hexData = {
                (byte)0xAA, (byte)0x55, 
                (byte)0x01, (byte)0x02, (byte)0x03,
                (byte)0xBB
            };
            
            out.write(hexData);
            out.flush();
            
            serialPort.close();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 示例3: 循环读取数据
     */
    public static void example3_ContinuousRead() {
        try {
            SerialPort serialPort = new SerialPort("/dev/ttyS2", 256000);
            InputStream in = serialPort.getInputStream();
            
            byte[] buffer = new byte[256];
            while (true) {
                int available = in.available();
                if (available > 0) {
                    int len = in.read(buffer);
                    if (len > 0) {
                        // 处理接收到的数据
                        processReceivedData(buffer, len);
                    }
                }
                
                // 避免CPU占用过高
                Thread.sleep(10);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 示例4: 使用不同波特率
     */
    public static void example4_DifferentBaudrates() {
        // 256K波特率
        try {
            SerialPort sp1 = new SerialPort("/dev/ttyS0", 256000);
            // 使用sp1...
            sp1.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // 115200波特率
        try {
            SerialPort sp2 = new SerialPort("/dev/ttyS1", 115200);
            // 使用sp2...
            sp2.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // 921600波特率
        try {
            SerialPort sp3 = new SerialPort("/dev/ttyS2", 921600);
            // 使用sp3...
            sp3.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 示例5: 检查可用串口
     */
    public static void example5_ListSerialPorts() {
        String[] ports = SerialPort.getSerialPorts();
        
        System.out.println("可用串口:");
        for (String port : ports) {
            System.out.println("  - " + port);
        }
        
        // 检查波特率是否有效
        if (SerialPort.isValidBaudrate(256000)) {
            System.out.println("256000 波特率有效");
        }
    }
    
    /**
     * 示例6: 完整的通信协议实现
     */
    public static void example6_ProtocolImplementation() {
        try {
            SerialPort serialPort = new SerialPort("/dev/ttyS0", 256000);
            InputStream in = serialPort.getInputStream();
            OutputStream out = serialPort.getOutputStream();
            
            // 协议: 帧头(2字节) + 长度(1字节) + 数据(N字节) + 校验(1字节)
            
            // 发送数据帧
            byte[] payload = "Test Data".getBytes();
            byte[] frame = new byte[payload.length + 4];
            frame[0] = (byte)0xAA;  // 帧头1
            frame[1] = (byte)0x55;  // 帧头2
            frame[2] = (byte)payload.length;  // 数据长度
            System.arraycopy(payload, 0, frame, 3, payload.length);
            
            // 计算校验和
            byte checksum = 0;
            for (int i = 0; i < frame.length - 1; i++) {
                checksum ^= frame[i];
            }
            frame[frame.length - 1] = checksum;
            
            // 发送
            out.write(frame);
            out.flush();
            
            serialPort.close();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private static void processReceivedData(byte[] buffer, int len) {
        // 处理接收到的数据
        System.out.println("Received " + len + " bytes");
    }
}
