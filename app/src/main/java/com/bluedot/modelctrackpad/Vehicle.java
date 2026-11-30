package com.bluedot.modelctrackpad;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A vehicle the app can control, and the network endpoints used to reach it.
 *
 * <p>To add a vehicle, add an entry to {@link #ALL}. The selected vehicle is remembered
 * across app restarts and shared by both control screens.
 */
public final class Vehicle {

    /** Vehicles shown in the selector, in display order. The first one is the default. */
    public static final List<Vehicle> ALL = Collections.unmodifiableList(Arrays.asList(
            new Vehicle("MODEL C", "raspberrypi", 21567, 8000),
            new Vehicle("MODEL G", "192.168.4.1", 8095, 8000)
    ));

    private static final String PREFS_NAME = "vehicle";
    private static final String KEY_SELECTED = "selected_vehicle";

    // Read by the background threads that send control commands.
    private static volatile Vehicle current = ALL.get(0);

    public final String name;
    /** Hostname or IP address of the vehicle. */
    public final String host;
    /** TCP port that receives the "L,R,V,tilt" control commands. */
    public final int controlPort;
    /** HTTP port that serves the MJPEG video stream. */
    public final int videoPort;

    public Vehicle(String name, String host, int controlPort, int videoPort) {
        this.name = name;
        this.host = host;
        this.controlPort = controlPort;
        this.videoPort = videoPort;
    }

    public String videoUrl() {
        return "http://" + host + ":" + videoPort + "/stream.mjpg";
    }

    /** True for the robot dog, which gets the SETUP page instead of button control. */
    public boolean hasSetupPage() {
        return "MODEL G".equals(name);
    }

    /**
     * True for the robot dog, whose vertical slider sets body height: the slider stays
     * where it's left. Other vehicles use it for vertical thrust, so it springs back to 0.
     */
    public boolean verticalSliderStays() {
        return hasSetupPage();
    }

    /** The vehicle that commands and video currently go to. */
    public static Vehicle current() {
        return current;
    }

    /** Restores the last selected vehicle, falling back to the first one in {@link #ALL}. */
    public static void load(Context context) {
        String name = prefs(context).getString(KEY_SELECTED, null);
        for (Vehicle vehicle : ALL) {
            if (vehicle.name.equals(name)) {
                current = vehicle;
                return;
            }
        }
        current = ALL.get(0);
    }

    /** Makes {@code vehicle} the target for commands and video, and remembers the choice. */
    public static void select(Context context, Vehicle vehicle) {
        current = vehicle;
        prefs(context).edit().putString(KEY_SELECTED, vehicle.name).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Used by the selector's adapter to display the vehicle. */
    @NonNull
    @Override
    public String toString() {
        return name;
    }
}
