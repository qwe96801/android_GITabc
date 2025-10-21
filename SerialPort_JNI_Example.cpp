/*
 * Android SerialPort JNI 实现示例
 * 支持256000波特率
 * 适用于Android 12
 */

#include <termios.h>
#include <unistd.h>
#include <sys/types.h>
#include <sys/stat.h>
#include <fcntl.h>
#include <string.h>
#include <jni.h>
#include <linux/serial.h>
#include <sys/ioctl.h>

#include "android/log.h"

static const char *TAG = "SerialPort";
#define LOGI(fmt, args...) __android_log_print(ANDROID_LOG_INFO,  TAG, fmt, ##args)
#define LOGD(fmt, args...) __android_log_print(ANDROID_LOG_DEBUG, TAG, fmt, ##args)
#define LOGE(fmt, args...) __android_log_print(ANDROID_LOG_ERROR, TAG, fmt, ##args)

/*
 * 获取标准波特率
 * 新增256000波特率支持
 */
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
        case 256000: return B256000;  // ★★★ 新增256K波特率支持 ★★★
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

/*
 * 备选方案：使用BOTHER模式设置非标准波特率
 * 当标准波特率不可用时使用
 */
static int setBaudrateCustom(int fd, int baudrate)
{
#ifdef BOTHER
    struct termios2 tio;
    
    if (ioctl(fd, TCGETS2, &tio)) {
        LOGE("TCGETS2 failed: %s", strerror(errno));
        return -1;
    }
    
    tio.c_cflag &= ~CBAUD;
    tio.c_cflag |= BOTHER;
    tio.c_ispeed = baudrate;
    tio.c_ospeed = baudrate;
    
    if (ioctl(fd, TCSETS2, &tio)) {
        LOGE("TCSETS2 failed: %s", strerror(errno));
        return -1;
    }
    
    LOGI("Custom baudrate %d set successfully using BOTHER mode", baudrate);
    return 0;
#else
    LOGE("BOTHER mode not supported");
    return -1;
#endif
}

/*
 * Class:     android_serialport_SerialPort
 * Method:    open
 * Signature: (Ljava/lang/String;II)Ljava/io/FileDescriptor;
 */
JNIEXPORT jobject JNICALL Java_android_serialport_SerialPort_open
  (JNIEnv *env, jclass thiz, jstring path, jint baudrate, jint flags)
{
    int fd;
    speed_t speed;
    jobject mFileDescriptor;

    LOGD("Opening serial port: baudrate=%d", baudrate);

    /* 获取波特率 */
    speed = getBaudrate(baudrate);
    if (speed == -1) {
        LOGE("Invalid baudrate %d", baudrate);
        /* 尝试使用自定义波特率模式 */
        speed = 0;  // 后续使用BOTHER模式
    }

    /* 打开串口设备文件 */
    const char *path_utf = env->GetStringUTFChars(path, NULL);
    LOGI("Opening device: %s", path_utf);
    
    fd = open(path_utf, O_RDWR | O_NOCTTY | O_NONBLOCK | flags);
    
    env->ReleaseStringUTFChars(path, path_utf);
    
    if (fd == -1) {
        LOGE("Cannot open port: %s", strerror(errno));
        /* 抛出IOException */
        jclass ioException = env->FindClass("java/io/IOException");
        env->ThrowNew(ioException, "Cannot open serial port");
        return NULL;
    }

    /* 配置串口参数 */
    struct termios cfg;
    
    if (tcgetattr(fd, &cfg)) {
        LOGE("tcgetattr() failed: %s", strerror(errno));
        close(fd);
        jclass ioException = env->FindClass("java/io/IOException");
        env->ThrowNew(ioException, "tcgetattr failed");
        return NULL;
    }

    /* 设置为原始模式 */
    cfmakeraw(&cfg);
    
    /* 设置波特率 */
    if (speed != 0) {
        // 使用标准波特率
        cfsetispeed(&cfg, speed);
        cfsetospeed(&cfg, speed);
    }

    /* 配置串口参数 */
    cfg.c_cflag |= (CLOCAL | CREAD);    // 启用接收器，本地连接
    cfg.c_cflag &= ~CSIZE;               // 字符长度掩码
    cfg.c_cflag |= CS8;                  // 8位数据位
    cfg.c_cflag &= ~PARENB;              // 无奇偶校验
    cfg.c_cflag &= ~CSTOPB;              // 1位停止位
    cfg.c_cflag &= ~CRTSCTS;             // 无硬件流控制
    
    cfg.c_iflag &= ~(IXON | IXOFF | IXANY);  // 无软件流控制
    cfg.c_lflag &= ~(ICANON | ECHO | ECHOE | ISIG);  // 原始输入模式
    cfg.c_oflag &= ~OPOST;               // 原始输出模式
    
    cfg.c_cc[VMIN] = 0;                  // 非阻塞模式
    cfg.c_cc[VTIME] = 0;

    /* 应用配置 */
    if (tcsetattr(fd, TCSANOW, &cfg)) {
        LOGE("tcsetattr() failed: %s", strerror(errno));
        close(fd);
        jclass ioException = env->FindClass("java/io/IOException");
        env->ThrowNew(ioException, "tcsetattr failed");
        return NULL;
    }

    /* 如果标准波特率不可用，使用自定义模式 */
    if (speed == 0) {
        if (setBaudrateCustom(fd, baudrate) < 0) {
            close(fd);
            jclass ioException = env->FindClass("java/io/IOException");
            env->ThrowNew(ioException, "Cannot set custom baudrate");
            return NULL;
        }
    }

    /* 清空串口缓冲区 */
    tcflush(fd, TCIOFLUSH);

    LOGI("Serial port opened successfully, fd=%d, baudrate=%d", fd, baudrate);

    /* 创建FileDescriptor对象并返回 */
    jclass cFileDescriptor = env->FindClass("java/io/FileDescriptor");
    jmethodID iFileDescriptor = env->GetMethodID(cFileDescriptor, "<init>", "()V");
    jfieldID descriptorID = env->GetFieldID(cFileDescriptor, "descriptor", "I");
    
    mFileDescriptor = env->NewObject(cFileDescriptor, iFileDescriptor);
    env->SetIntField(mFileDescriptor, descriptorID, (jint)fd);

    return mFileDescriptor;
}

/*
 * Class:     android_serialport_SerialPort
 * Method:    close
 * Signature: ()V
 */
JNIEXPORT void JNICALL Java_android_serialport_SerialPort_close
  (JNIEnv *env, jobject thiz)
{
    jclass SerialPortClass = env->GetObjectClass(thiz);
    jclass FileDescriptorClass = env->FindClass("java/io/FileDescriptor");

    jfieldID mFdID = env->GetFieldID(SerialPortClass, "mFd", "Ljava/io/FileDescriptor;");
    jfieldID descriptorID = env->GetFieldID(FileDescriptorClass, "descriptor", "I");

    jobject mFd = env->GetObjectField(thiz, mFdID);
    jint descriptor = env->GetIntField(mFd, descriptorID);

    LOGI("Closing serial port, fd=%d", descriptor);
    close(descriptor);
}

/*
 * JNI_OnLoad函数 - 库加载时调用
 */
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved)
{
    JNIEnv *env = NULL;
    
    if (vm->GetEnv((void **)&env, JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }
    
    LOGI("SerialPort JNI library loaded");
    return JNI_VERSION_1_6;
}
