# Android.mk 文件示例
# 用于编译串口JNI库

LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

LOCAL_MODULE    := serial_port
LOCAL_SRC_FILES := SerialPort.cpp

LOCAL_LDLIBS := -llog

include $(BUILD_SHARED_LIBRARY)