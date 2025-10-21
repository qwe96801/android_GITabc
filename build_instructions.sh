#!/bin/bash

# Android 12 添加256K波特率编译脚本
# 使用方法: ./build_instructions.sh

echo "=========================================="
echo "Android 12 添加256K波特率编译指南"
echo "=========================================="

# 设置环境变量
export ANDROID_ROOT=/path/to/your/android12/source
export KERNEL_ROOT=$ANDROID_ROOT/kernel/common
export DEVICE_NAME=your_device_name

echo "1. 设置Android编译环境"
echo "cd $ANDROID_ROOT"
echo "source build/envsetup.sh"
echo "lunch $DEVICE_NAME-userdebug"
echo ""

echo "2. 修改内核头文件"
echo "编辑文件: $KERNEL_ROOT/include/uapi/asm-generic/termbits.h"
echo "添加: #define B256000  0010020"
echo ""

echo "3. 编译内核"
echo "cd $KERNEL_ROOT"
echo "make clean"
echo "make -j\$(nproc) ARCH=arm64 CROSS_COMPILE=aarch64-linux-android-"
echo ""

echo "4. 编译Framework"
echo "cd $ANDROID_ROOT"
echo "make -j\$(nproc) framework"
echo ""

echo "5. 编译串口JNI库"
echo "cd packages/apps/SerialPort/jni"
echo "ndk-build"
echo ""

echo "6. 完整系统编译"
echo "cd $ANDROID_ROOT"
echo "make -j\$(nproc)"
echo ""

echo "7. 刷写到设备"
echo "fastboot flash boot boot.img"
echo "fastboot flash system system.img"
echo "fastboot reboot"
echo ""

echo "=========================================="
echo "编译完成后的验证步骤:"
echo "=========================================="
echo "1. 检查内核是否支持256K波特率:"
echo "   adb shell cat /proc/tty/driver/serial"
echo ""
echo "2. 测试串口设备:"
echo "   adb shell ls -l /dev/tty*"
echo ""
echo "3. 运行测试程序验证256K波特率"
echo ""

# 创建验证脚本
cat > verify_256k_support.sh << 'EOF'
#!/bin/bash
echo "验证256K波特率支持..."

# 检查内核支持
echo "1. 检查内核波特率支持:"
adb shell "grep -r 'B256000' /proc/config.gz" 2>/dev/null || echo "内核配置检查失败"

# 检查设备节点
echo "2. 检查串口设备:"
adb shell "ls -l /dev/tty* | head -10"

# 检查系统属性
echo "3. 检查系统串口属性:"
adb shell "getprop | grep -i serial"

echo "验证完成"
EOF

chmod +x verify_256k_support.sh

echo "验证脚本已创建: verify_256k_support.sh"
echo "运行 ./verify_256k_support.sh 来验证修改是否生效"