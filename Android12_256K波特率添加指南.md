# Android 12 添加256K波特率串口支持指南

## 概述
在Android 12中添加256K(256000)波特率支持需要修改多个层面的代码：
1. **内核层** - Linux内核的termios定义
2. **HAL层** - SerialPort的JNI实现
3. **Framework层** - Java SerialPort类

---

## 一、内核层修改

### 1.1 修改位置
需要确保Linux内核支持256000波特率。通常在：
- `kernel/include/uapi/asm-generic/termbits.h`

### 1.2 检查波特率定义
确认内核中是否已定义B256000：
```c
#define B230400  0010003
#define B460800  0010004
#define B500000  0010005
#define B576000  0010006
#define B921600  0010007
#define B1000000 0010010
#define B1152000 0010011
#define B1500000 0010012
#define B2000000 0010013
#define B2500000 0010014
#define B3000000 0010015
#define B3500000 0010016
#define B4000000 0010017
```

如果没有B256000，需要添加（但通常现代内核已经通过其他方式支持）。

---

## 二、HAL层修改 (SerialPort JNI)

### 2.1 修改文件位置
Android SerialPort通常在以下位置（根据您的源码结构可能不同）：
- `frameworks/base/core/jni/android_hardware_SerialPort.cpp`
- 或者在vendor目录的自定义SerialPort实现中

### 2.2 修改SerialPort JNI代码

在JNI层的open方法中，添加256000波特率的支持：

```cpp
static speed_t getBaudrate(jint baudrate)
{
    switch(baudrate) {
    case 0: return B0;
    case 50: return B50;
    case 75: return B75;
    case 110: return B110;
    case 134: return B134;
    case 150: return B150;
    case 200: return B200;
    case 300: return B300;
    case 600: return B600;
    case 1200: return B1200;
    case 1800: return B1800;
    case 2400: return B2400;
    case 4800: return B4800;
    case 9600: return B9600;
    case 19200: return B19200;
    case 38400: return B38400;
    case 57600: return B57600;
    case 115200: return B115200;
    case 230400: return B230400;
    case 256000: return B256000;  // 添加这一行
    case 460800: return B460800;
    case 500000: return B500000;
    case 576000: return B576000;
    case 921600: return B921600;
    case 1000000: return B1000000;
    case 1152000: return B1152000;
    case 1500000: return B1500000;
    case 2000000: return B2000000;
    case 2500000: return B2500000;
    case 3000000: return B3000000;
    case 3500000: return B3500000;
    case 4000000: return B4000000;
    default: return -1;
    }
}
```

### 2.3 完整的JNI实现示例

如果您的项目中没有SerialPort实现，完整的JNI代码框架：

```cpp
#include <termios.h>
#include <unistd.h>
#include <sys/types.h>
#include <sys/stat.h>
#include <fcntl.h>
#include <string.h>
#include <jni.h>

static speed_t getBaudrate(jint baudrate)
{
    switch(baudrate) {
        case 9600: return B9600;
        case 19200: return B19200;
        case 38400: return B38400;
        case 57600: return B57600;
        case 115200: return B115200;
        case 230400: return B230400;
        case 256000: return B256000;  // 新增256K支持
        case 460800: return B460800;
        case 921600: return B921600;
        default: return -1;
    }
}

JNIEXPORT jobject JNICALL Java_android_serialport_SerialPort_open
  (JNIEnv *env, jclass thiz, jstring path, jint baudrate, jint flags)
{
    int fd;
    speed_t speed;
    jobject mFileDescriptor;

    // 检查波特率
    speed = getBaudrate(baudrate);
    if (speed == -1) {
        // 抛出异常
        return NULL;
    }

    // 打开串口设备
    const char *path_utf = (*env)->GetStringUTFChars(env, path, NULL);
    fd = open(path_utf, O_RDWR | flags);
    (*env)->ReleaseStringUTFChars(env, path, path_utf);
    
    if (fd == -1) {
        // 打开失败
        return NULL;
    }

    // 配置串口参数
    struct termios cfg;
    if (tcgetattr(fd, &cfg)) {
        close(fd);
        return NULL;
    }

    cfmakeraw(&cfg);
    cfsetispeed(&cfg, speed);
    cfsetospeed(&cfg, speed);

    if (tcsetattr(fd, TCSANOW, &cfg)) {
        close(fd);
        return NULL;
    }

    // 创建FileDescriptor对象
    jclass cFileDescriptor = (*env)->FindClass(env, "java/io/FileDescriptor");
    jmethodID iFileDescriptor = (*env)->GetMethodID(env, cFileDescriptor, "<init>", "()V");
    jfieldID descriptorID = (*env)->GetFieldID(env, cFileDescriptor, "descriptor", "I");
    mFileDescriptor = (*env)->NewObject(env, cFileDescriptor, iFileDescriptor);
    (*env)->SetIntField(env, mFileDescriptor, descriptorID, (jint)fd);

    return mFileDescriptor;
}

JNIEXPORT void JNICALL Java_android_serialport_SerialPort_close
  (JNIEnv *env, jobject thiz)
{
    jclass SerialPortClass = (*env)->GetObjectClass(env, thiz);
    jclass FileDescriptorClass = (*env)->FindClass(env, "java/io/FileDescriptor");

    jfieldID mFdID = (*env)->GetFieldID(env, SerialPortClass, "mFd", "Ljava/io/FileDescriptor;");
    jfieldID descriptorID = (*env)->GetFieldID(env, FileDescriptorClass, "descriptor", "I");

    jobject mFd = (*env)->GetObjectField(env, thiz, mFdID);
    jint descriptor = (*env)->GetIntField(env, mFd, descriptorID);

    close(descriptor);
}
```

---

## 三、Framework层修改 (Java层)

### 3.1 修改SerialPort.java

如果您有自定义的SerialPort类，或者使用第三方库，需要确保Java层支持256000这个值。

典型的SerialPort.java示例：

```java
package android.serialport;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class SerialPort {

    private static final String TAG = "SerialPort";

    // 支持的波特率
    public static final int BAUDRATE_9600 = 9600;
    public static final int BAUDRATE_19200 = 19200;
    public static final int BAUDRATE_38400 = 38400;
    public static final int BAUDRATE_57600 = 57600;
    public static final int BAUDRATE_115200 = 115200;
    public static final int BAUDRATE_230400 = 230400;
    public static final int BAUDRATE_256000 = 256000;  // 新增256K
    public static final int BAUDRATE_460800 = 460800;
    public static final int BAUDRATE_921600 = 921600;

    private FileDescriptor mFd;
    private FileInputStream mFileInputStream;
    private FileOutputStream mFileOutputStream;

    public SerialPort(File device, int baudrate, int flags) throws SecurityException, IOException {
        
        // 检查访问权限
        if (!device.canRead() || !device.canWrite()) {
            try {
                Process su = Runtime.getRuntime().exec("/system/bin/su");
                String cmd = "chmod 666 " + device.getAbsolutePath() + "\n" + "exit\n";
                su.getOutputStream().write(cmd.getBytes());
                if ((su.waitFor() != 0) || !device.canRead() || !device.canWrite()) {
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

    public SerialPort(String path, int baudrate) throws SecurityException, IOException {
        this(new File(path), baudrate, 0);
    }

    // JNI方法
    private native static FileDescriptor open(String path, int baudrate, int flags);
    public native void close();

    public InputStream getInputStream() {
        return mFileInputStream;
    }

    public OutputStream getOutputStream() {
        return mFileOutputStream;
    }

    static {
        System.loadLibrary("serial_port");
    }
}
```

---

## 四、编译和集成步骤

### 4.1 JNI编译配置

创建 `Android.mk` 文件（如果使用Android.mk构建系统）：

```makefile
LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

LOCAL_MODULE    := serial_port
LOCAL_SRC_FILES := SerialPort.c
LOCAL_LDLIBS    := -llog

include $(BUILD_SHARED_LIBRARY)
```

或者使用 `Android.bp` (推荐用于Android 12)：

```json
cc_library_shared {
    name: "libserial_port",
    srcs: ["SerialPort.cpp"],
    shared_libs: [
        "liblog",
        "libutils",
    ],
    cflags: [
        "-Wall",
        "-Werror",
    ],
}
```

### 4.2 添加到系统编译

在设备的device.mk或相关配置文件中添加：

```makefile
PRODUCT_PACKAGES += \
    libserial_port
```

### 4.3 SELinux权限配置

如果系统启用了SELinux，需要添加相关权限策略：

在 `device/your_device/sepolicy/file_contexts` 中：
```
/dev/ttyS[0-9]*     u:object_r:serial_device:s0
/dev/ttyUSB[0-9]*   u:object_r:serial_device:s0
```

在相关的te文件中添加访问权限。

---

## 五、使用示例

### 5.1 应用层使用

```java
try {
    SerialPort serialPort = new SerialPort("/dev/ttyS0", 256000);
    InputStream inputStream = serialPort.getInputStream();
    OutputStream outputStream = serialPort.getOutputStream();
    
    // 读写串口数据
    byte[] buffer = new byte[64];
    int size = inputStream.read(buffer);
    outputStream.write(buffer);
    
} catch (IOException e) {
    e.printStackTrace();
}
```

---

## 六、验证方法

### 6.1 检查波特率设置

使用adb shell验证：

```bash
adb shell
stty -F /dev/ttyS0
```

### 6.2 测试串口通信

```bash
# 设置波特率
stty -F /dev/ttyS0 256000

# 发送数据
echo "test" > /dev/ttyS0

# 接收数据
cat /dev/ttyS0
```

---

## 七、注意事项

1. **硬件支持**：确保硬件UART控制器支持256000波特率
2. **驱动支持**：检查串口驱动是否支持该波特率
3. **时钟精度**：256K不是标准波特率，可能存在时钟分频误差
4. **兼容性**：建议测试数据传输的稳定性和准确性

---

## 八、常见问题

### Q1: 设置256000波特率后无法通信？
- 检查硬件是否支持
- 验证时钟分频配置
- 确认对端设备也设置为256000

### Q2: 编译时找不到B256000定义？
- 检查内核版本，确保kernel headers包含该定义
- 可能需要更新内核或使用自定义波特率设置方法

### Q3: 如何支持非标准波特率？
- 使用ioctl的TCSETS2和termios2结构
- 示例代码：
```c
#include <linux/termios.h>
#include <sys/ioctl.h>

struct termios2 tio;
ioctl(fd, TCGETS2, &tio);
tio.c_cflag &= ~CBAUD;
tio.c_cflag |= BOTHER;
tio.c_ispeed = 256000;
tio.c_ospeed = 256000;
ioctl(fd, TCSETS2, &tio);
```

---

## 总结

添加256K波特率支持的关键步骤：
1. ✅ 确认内核支持B256000或使用BOTHER模式
2. ✅ 在JNI层getBaudrate函数中添加case 256000
3. ✅ 在Java层添加常量定义
4. ✅ 重新编译系统或模块
5. ✅ 验证功能

如有问题，请检查内核日志和串口驱动实现。
