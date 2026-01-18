
package com.android.settingslib;

import android.content.Context;
import android.provider.DeviceConfig;
import android.util.AttributeSet;
import android.util.Log;

import androidx.preference.SwitchPreferenceCompat;

import java.util.concurrent.Executor;

public class DeviceConfigSwitchPreference extends SwitchPreferenceCompat {

    private static final String TAG = "DeviceConfigSwitchPreference";

    private String mNamespace;
    private String mDeviceConfigKey;
    private boolean mDefaultValue;

    private final Executor mExecutor;
    private boolean mRegistered;

    private final DeviceConfig.OnPropertiesChangedListener mListener =
            properties -> {
                if (properties.getKeyset().contains(mDeviceConfigKey)) {
                    setChecked(properties.getBoolean(
                            mDeviceConfigKey, mDefaultValue));
                }
            };

    public DeviceConfigSwitchPreference(Context context) {
        this(context, null);
    }

    public DeviceConfigSwitchPreference(Context context, AttributeSet attrs) {
        this(context, attrs,
                androidx.preference.R.attr.switchPreferenceCompatStyle);
    }

    public DeviceConfigSwitchPreference(
            Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        mExecutor = context.getMainExecutor();

        android.content.res.TypedArray a = context.obtainStyledAttributes(
                attrs,
                R.styleable.DeviceConfigSwitchPreference,
                defStyleAttr,
                0);

        mNamespace = a.getString(
                R.styleable.DeviceConfigSwitchPreference_deviceConfigNamespace);

        mDeviceConfigKey = a.getString(
                R.styleable.DeviceConfigSwitchPreference_deviceConfigKey);

        mDefaultValue = a.getBoolean(
                R.styleable.DeviceConfigSwitchPreference_deviceConfigDefaultValue,
                false);

        a.recycle();

        if (mNamespace == null || mDeviceConfigKey == null) {
            throw new IllegalArgumentException(
                    "deviceConfigNamespace and deviceConfigKey are required");
        }

        setChecked(readValue());
    }

    private boolean readValue() {
        return DeviceConfig.getBoolean(
                mNamespace,
                mDeviceConfigKey,
                mDefaultValue);
    }

    @Override
    public boolean callChangeListener(Object newValue) {
        if (!super.callChangeListener(newValue)) {
            return false;
        }

        boolean success = DeviceConfig.setProperty(
                mNamespace,
                mDeviceConfigKey,
                Boolean.toString((Boolean) newValue),
                false);

        if (!success) {
            Log.e(TAG, "Failed to write DeviceConfig: "
                    + mNamespace + "/" + mDeviceConfigKey);
        }

        return success;
    }

    @Override
    public void onAttached() {
        super.onAttached();

        DeviceConfig.addOnPropertiesChangedListener(
                mNamespace,
                mExecutor,
                mListener);

        mRegistered = true;

        setChecked(readValue());
    }

    @Override
    public void onDetached() {
        if (mRegistered) {
            DeviceConfig.removeOnPropertiesChangedListener(mListener);
            mRegistered = false;
        }

        super.onDetached();
    }
}

