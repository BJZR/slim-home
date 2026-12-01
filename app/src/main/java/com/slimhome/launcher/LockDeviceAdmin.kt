package com.slimhome.launcher

import android.app.admin.DeviceAdminReceiver

/** Solo concede la política force-lock, activada explícitamente por el usuario. */
class LockDeviceAdmin : DeviceAdminReceiver()
