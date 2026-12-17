package com.winlator.cmod.core;

import android.content.Context;

public abstract class GPUInformation {
    public static boolean isDriverSupported(String driverName, Context context) {
        return false;
    }
}
