/*
 * 测试256K波特率的示例代码
 * 可以在Android应用中使用此代码测试串口功能
 */

import android.serialport.SerialPort;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class SerialPortTest {
    
    private SerialPort mSerialPort;
    private OutputStream mOutputStream;
    private InputStream mInputStream;
    
    /**
     * 打开256K波特率的串口
     */
    public boolean openSerialPort(String devicePath) {
        try {
            // 使用256K波特率打开串口
            mSerialPort = new SerialPort(
                new File(devicePath), 
                SerialPort.BAUDRATE_256000,  // 256K波特率
                0  // flags
            );
            
            mOutputStream = mSerialPort.getOutputStream();
            mInputStream = mSerialPort.getInputStream();
            
            System.out.println("串口打开成功，波特率: 256000");
            return true;
            
        } catch (SecurityException e) {
            System.err.println("串口权限错误: " + e.getMessage());
            return false;
        } catch (IOException e) {
            System.err.println("串口IO错误: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * 发送数据
     */
    public boolean sendData(byte[] data) {
        try {
            if (mOutputStream != null) {
                mOutputStream.write(data);
                mOutputStream.flush();
                System.out.println("发送数据成功，长度: " + data.length);
                return true;
            }
        } catch (IOException e) {
            System.err.println("发送数据失败: " + e.getMessage());
        }
        return false;
    }
    
    /**
     * 接收数据
     */
    public byte[] receiveData(int maxLength) {
        try {
            if (mInputStream != null && mInputStream.available() > 0) {
                byte[] buffer = new byte[maxLength];
                int size = mInputStream.read(buffer);
                if (size > 0) {
                    byte[] result = new byte[size];
                    System.arraycopy(buffer, 0, result, 0, size);
                    System.out.println("接收数据成功，长度: " + size);
                    return result;
                }
            }
        } catch (IOException e) {
            System.err.println("接收数据失败: " + e.getMessage());
        }
        return null;
    }
    
    /**
     * 关闭串口
     */
    public void closeSerialPort() {
        if (mSerialPort != null) {
            mSerialPort.close();
            mSerialPort = null;
            mOutputStream = null;
            mInputStream = null;
            System.out.println("串口已关闭");
        }
    }
    
    /**
     * 测试256K波特率通信
     */
    public void testCommunication() {
        String devicePath = "/dev/ttyUSB0";  // 根据实际设备修改
        
        if (openSerialPort(devicePath)) {
            // 发送测试数据
            String testMessage = "Hello 256K Baudrate!";
            sendData(testMessage.getBytes());
            
            // 等待一段时间
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            
            // 接收数据
            byte[] receivedData = receiveData(1024);
            if (receivedData != null) {
                String receivedMessage = new String(receivedData);
                System.out.println("接收到: " + receivedMessage);
            }
            
            closeSerialPort();
        }
    }
    
    /**
     * 检查波特率支持
     */
    public void checkBaudrateSupport() {
        System.out.println("检查256K波特率支持:");
        boolean supported = SerialPort.isBaudrateSupported(256000);
        System.out.println("256K波特率支持: " + (supported ? "是" : "否"));
        
        System.out.println("所有支持的波特率:");
        int[] supportedBaudrates = SerialPort.getSupportedBaudrates();
        for (int baudrate : supportedBaudrates) {
            System.out.println("  " + baudrate);
        }
    }
    
    public static void main(String[] args) {
        SerialPortTest test = new SerialPortTest();
        test.checkBaudrateSupport();
        test.testCommunication();
    }
}