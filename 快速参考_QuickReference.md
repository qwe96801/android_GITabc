# Android 12 添加256K波特率 - 快速参考

## 📋 修改清单

### 1️⃣ JNI层修改 (必须)
**文件**: `frameworks/base/core/jni/android_hardware_SerialPort.cpp`  
或您的vendor目录下的SerialPort实现

```cpp
// 在getBaudrate函数中添加:
case 256000: return B256000;  // ← 添加这一行
```

参考完整实现: `SerialPort_JNI_Example.cpp`

---

### 2️⃣ Java层修改 (必须)
**文件**: `frameworks/base/core/java/android/serialport/SerialPort.java`  
或您的应用SerialPort类

```java
// 添加常量定义:
public static final int BAUDRATE_256000 = 256000;  // ← 添加这一行
```

参考完整实现: `SerialPort_Java_Example.java`

---

### 3️⃣ 内核层检查 (可选但推荐)
检查内核是否已支持B256000:

```bash
cd kernel
grep -r "B256000" include/
```

如果没有定义B256000，使用BOTHER模式（JNI示例已包含）

参考详细说明: `kernel_modification_guide.txt`

---

## 🔧 编译配置

### Android.bp (Android 12推荐)
参考文件: `Android.bp`

关键配置:
```bp
cc_library_shared {
    name: "libserial_port",
    srcs: ["SerialPort_JNI_Example.cpp"],
    shared_libs: ["liblog", "libutils", "libnativehelper"],
}
```

---

## 💻 使用方法

### 基本用法
```java
// 打开256K波特率串口
SerialPort serialPort = new SerialPort("/dev/ttyS0", 256000);
InputStream in = serialPort.getInputStream();
OutputStream out = serialPort.getOutputStream();

// 发送数据
out.write("Hello".getBytes());

// 接收数据
byte[] buffer = new byte[128];
int len = in.read(buffer);

// 关闭
serialPort.close();
```

更多示例参考: `使用示例_UsageExample.java`

---

## ✅ 验证测试

### 1. 使用stty命令测试
```bash
adb shell
stty -F /dev/ttyS0 256000
stty -F /dev/ttyS0 speed  # 验证设置
```

### 2. 查看日志
```bash
adb logcat -s SerialPort:V
dmesg | grep -i uart
```

### 3. 回环测试
将TX和RX短接，发送数据验证能否正确接收

---

## 📁 文件说明

| 文件名 | 说明 |
|--------|------|
| `Android12_256K波特率添加指南.md` | 完整详细指南 |
| `SerialPort_JNI_Example.cpp` | JNI层完整实现代码 |
| `SerialPort_Java_Example.java` | Java层完整实现代码 |
| `使用示例_UsageExample.java` | 应用层使用示例(6个例子) |
| `Android.bp` | 编译配置文件 |
| `kernel_modification_guide.txt` | 内核层详细说明 |
| `快速参考_QuickReference.md` | 本文件 |

---

## ⚠️ 注意事项

1. **硬件支持**: 确认UART硬件支持256000波特率
2. **时钟精度**: 检查UART时钟分频是否能精确得到256000
3. **测试验证**: 修改后务必进行充分测试
4. **SELinux**: 注意配置串口设备访问权限

---

## 🚀 快速开始步骤

```bash
# 1. 修改JNI代码 (添加case 256000: return B256000;)
vim frameworks/.../SerialPort.cpp

# 2. 修改Java代码 (添加BAUDRATE_256000 = 256000;)
vim frameworks/.../SerialPort.java

# 3. 编译
mmm frameworks/...  # 或使用m编译整个系统

# 4. 刷入设备
adb reboot bootloader
fastboot flash system system.img
fastboot reboot

# 5. 测试
adb shell stty -F /dev/ttyS0 256000
```

---

## 📞 故障排查

### 问题: 设置后无法通信
- [ ] 检查硬件连接
- [ ] 验证对端设备波特率
- [ ] 查看内核日志: `dmesg | grep tty`

### 问题: 编译错误找不到B256000
- [ ] 使用BOTHER模式（参考JNI示例代码）
- [ ] 检查内核版本

### 问题: 数据乱码
- [ ] 确认波特率设置正确
- [ ] 检查数据位、停止位、校验位配置
- [ ] 验证时钟精度

---

## 📚 相关资源

- Linux termios手册: `man termios`
- Android串口编程指南
- 内核串口驱动文档: `kernel/Documentation/serial/`

---

**最后更新**: 2025-10-21  
**适用版本**: Android 12  
**作者**: Cursor AI Assistant
