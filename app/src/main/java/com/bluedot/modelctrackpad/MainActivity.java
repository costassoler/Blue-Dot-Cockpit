package com.bluedot.modelctrackpad;
//recording imports:
import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.os.WorkSource;
import android.provider.Settings;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
//import com.google.android.material.snackbar.Snackbar;
import androidx.core.app.ActivityCompat;
import androidx.appcompat.app.AppCompatActivity;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.SparseIntArray;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;

//rov functions:

public class MainActivity extends AppCompatActivity implements SensorEventListener {
    private Sensor mySensor;
    private SensorManager SM;
    public static float fx = 0;
    public static float fy = 0;
    public static String CMD = "0,0,0";
    public static float a = 0;
    public static float b = 0;
    public static float c = 0;
    public static float fz = 0;
    public static float zeta = 0; //HERE
    public static float L=0;
    public static float R=0;
    public static float V=0;
    public static float ax;
    public static float az;
    public static float ay;
    public static float atot;
    public static double tilt=125;

    //Recording code:
    private static final String TAG = "MainActivity";
    private static final int REQUEST_CODE = 1000;
    private int mScreenDensity;
    Button btn_action;
    private MediaProjectionManager mProjectionManager;
    private static final int DISPLAY_WIDTH = 720;
    private static final int DISPLAY_HEIGHT = 1280;
    private MediaProjection mMediaProjection;
    private VirtualDisplay mVirtualDisplay;
    private MediaProjectionCallback mMediaProjectionCallback;
    private MediaRecorder mMediaRecorder;
    private static final SparseIntArray ORIENTATIONS = new SparseIntArray();
    private static final int REQUEST_PERMISSION_KEY = 1;
    boolean isRecording = false;


    public static String Result;
    public static Switch start;
    public static Switch CamStart;
    // Copies of the switch states, safe to read from the background thread that sends commands.
    private static volatile boolean armed = false;
    private static volatile boolean camTracking = false;
    public static String Thrust;
    public String[] readings;
    WebView webView;
    ImageView image;
    ImageView imagev;
    ImageView verticalBar;
    ImageView joystick;

    public static String Transmit = "GO";
    Button noviceButton;
    // A command that can't connect within this time is dropped, so an unreachable
    // vehicle can't build up a queue of stale commands.
    private static final int CONNECT_TIMEOUT_MS = 1000;



    ToggleButton toggle;


    TextView textView;
    TextView LeftReadout;
    TextView RightReadout;
    TextView VertReadout;
    TextView CamReadout;
    TextView Arm;
    TextView CamLock;

    public static int Vert = 100;

    //Recording Software:
    public static String fileName = null;
    ToggleButton toggleRecord;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE); //i think tells the phone youre gonna do stuff without the title
        getSupportActionBar().hide(); //hides the title bar
        setContentView(com.bluedot.modelctrackpad.R.layout.activity_main);
        Vehicle.load(this);


        //**RECORDING**//
        String[] PERMISSIONS = {
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_EXTERNAL_STORAGE
        };
        if (!Function.hasPermissions(this, PERMISSIONS)) {
            ActivityCompat.requestPermissions(this, PERMISSIONS, REQUEST_PERMISSION_KEY);
        }


        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);
        mScreenDensity = metrics.densityDpi;

        mMediaRecorder = new MediaRecorder();

        mProjectionManager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);


        btn_action = (Button) findViewById(com.bluedot.modelctrackpad.R.id.RecordButton);
        btn_action.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                onToggleScreenShare();

            }
        });
        //**END RECORDING**//



        webView = findViewById(com.bluedot.modelctrackpad.R.id.WebView);
        webView.loadUrl(Vehicle.current().videoUrl());
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        //webView.getSettings().getDisplayZoomControls();
        //webView.setWebViewClient(new WebViewClient()); //?
        webView.getSettings().setBuiltInZoomControls(true);
        //webView.setVerticalScrollBarEnabled(true);
        //TOGGLE USED TO BE HERE
        // Dark gray instead of white when there's no video, so the controls stay visible.
        webView.setBackgroundColor(Color.DKGRAY);
        webView.setWebViewClient(new VideoWebViewClient());



        //textView = findViewById(com.bluedot.modelctrackpad.R.id.textViewReadout);
        LeftReadout = findViewById(com.bluedot.modelctrackpad.R.id.LeftReadout);
        RightReadout = findViewById(com.bluedot.modelctrackpad.R.id.RightReadout);
        VertReadout = findViewById(com.bluedot.modelctrackpad.R.id.VertReadout);
        CamReadout = findViewById(com.bluedot.modelctrackpad.R.id.CamReadout);

        Arm = findViewById(com.bluedot.modelctrackpad.R.id.Arm);
        CamLock = findViewById(com.bluedot.modelctrackpad.R.id.CamLock);

        start=findViewById(com.bluedot.modelctrackpad.R.id.switch1);
        SM = (SensorManager) getSystemService(SENSOR_SERVICE);
        CamStart =findViewById(com.bluedot.modelctrackpad.R.id.CamSwitch);

        //accelerometer sensor:
        mySensor = SM.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        //register sensor listener:
        SM.registerListener(this, mySensor, SensorManager.SENSOR_DELAY_NORMAL);

        start = findViewById(com.bluedot.modelctrackpad.R.id.switch1);
        armed = start.isChecked();
        start.setOnCheckedChangeListener((button, isChecked) -> armed = isChecked);
        camTracking = CamStart.isChecked();
        CamStart.setOnCheckedChangeListener((button, isChecked) -> camTracking = isChecked);
        addTouchListener();

        // Back (button or gesture): stop any recording in progress, then leave.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isRecording) {
                    mMediaRecorder.stop();
                    mMediaRecorder.reset();
                    Log.v(TAG, "Stopping Recording");
                    stopScreenSharing();
                }
                finish();
            }
        });

        // Switching to novice mode, or for the dog, opening its SETUP page:
        noviceButton = findViewById(com.bluedot.modelctrackpad.R.id.NoviceButton);
        noviceButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Vehicle.current().hasSetupPage()) {
                    openSetup();
                } else {
                    openActivity2();
                }
            }
        });
        updateNoviceButton();

        setUpVehicleSelector();





    }


    private void setUpVehicleSelector() {
        Spinner selector = findViewById(com.bluedot.modelctrackpad.R.id.VehicleSelector);
        ArrayAdapter<Vehicle> adapter = new ArrayAdapter<>(
                this, com.bluedot.modelctrackpad.R.layout.vehicle_selector_item, Vehicle.ALL);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selector.setAdapter(adapter);
        selector.setSelection(Vehicle.ALL.indexOf(Vehicle.current()), false);
        selector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Vehicle selected = Vehicle.ALL.get(position);
                Vehicle previous = Vehicle.current();
                if (selected == previous) {
                    return;
                }
                // Disarm so the new vehicle doesn't start moving, and stop the old one
                // so it doesn't keep running on its last command.
                start.setChecked(false);
                sendStopCommand(previous);
                // Center the vertical slider so a dog height setting doesn't become
                // vertical thrust on the next vehicle.
                zeta = 0;
                if (verticalBar != null) verticalBar.setTranslationY(0);
                Vehicle.select(MainActivity.this, selected);
                webView.loadUrl(selected.videoUrl());
                updateNoviceButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /**
     * Sends a zero-thrust command to {@code vehicle}. Runs on the same serial executor as
     * {@link Socket_AsyncTask}, so it is sent after any command already queued for that vehicle.
     * A vehicle whose vertical slider stays put (the dog's body height) keeps its slider value.
     */
    private static void sendStopCommand(final Vehicle vehicle) {
        final long vertical = vehicle.verticalSliderStays() ? Math.round(zeta * 100) : 0;
        final String command = "0,0," + Math.max(-100, Math.min(100, vertical)) + "," + tilt;
        AsyncTask.SERIAL_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(vehicle.host, vehicle.controlPort), CONNECT_TIMEOUT_MS);
                    DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                    out.writeBytes(command);
                } catch (IOException e) {
                    Log.w(TAG, "Could not send stop command to " + vehicle.name, e);
                }
            }
        });
    }

    /** The dog has a SETUP page in place of button control. */
    private void updateNoviceButton() {
        noviceButton.setText(Vehicle.current().hasSetupPage() ? "SETUP" : "BUTTON CONTROL");
    }

    /**
     * Opens the dog's SETUP page. Disarms and stops the dog first, and pauses joystick
     * commands until the page closes (it sets {@link #Transmit} back to "GO").
     */
    public void openSetup() {
        start.setChecked(false);
        sendStopCommand(Vehicle.current());
        Transmit = "ABORT";
        startActivity(new Intent(this, SetupActivity.class));
    }

    public void openActivity2(){
        Intent intent = new Intent(this, Activity2.class);
        Transmit = "ABORT";
        Activity2.Transmit2 = "GO";
        startActivity(intent);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        //not in use

    }

    public static String makeCommands() {

        if (camTracking){
            atot = (az*az)+(ax*ax)+(ay*ay);
            tilt =  Math.round(Math.acos((az/Math.sqrt(atot)))*180/3.14)+35;



        }else{
            tilt=tilt;
        }

        //a = ((fx-180)/180)*60;
        a = Math.round(fx*100);
        //b = ((180-fy)/180)*100;
        b = Math.round(fy*100);
        c = Math.round(zeta*100);
        //b=Vert-100;
        //c=((250-fy)/250)*100;

        if (a>100){
            a=100;
        }
        if (a<-100){
            a=-100;
        }
        if (b>100){
            b=100;
        }
        if (b<-100){
            b=-100;
        }


        L = a+b;
        R = b-a;
        V = c;


        if (L>100f){
            L = 100f;
        }
        if(L<-100f){
            L = -100f;
        }

        if(R>100f){
            R = 100f;
        }
        if(R<-100f){
            R = -100f;
        }

        if(V<-100f){
            V=-100f;
        }

        if(V>100f){
            V=100f;
        }


        //R = Math.round(R/10)*10;
        //V = Math.round(V/10)*10;
        //L,R,V
        Thrust = String.valueOf(L) + "," + String.valueOf(R) + "," + String.valueOf(V);

        Result = Thrust+","+String.valueOf(tilt);

        return Result;
    }
    @Override
    public void onSensorChanged(SensorEvent event){

        ax = event.values[1];
        ay = event.values[0];
        az = event.values[2];
        makeCommands();
        readings = makeCommands().split(",");

        //textView.setText(makeCommands());
        LeftReadout.setText(readings[0]);
        RightReadout.setText(readings[1]);
        VertReadout.setText(readings[2]);
        CamReadout.setText(readings[3]);


        if (CamStart.isChecked()){
            CamLock.setText("UNLOCK CAMERA");



        }else{
            CamLock.setText("LOCK CAMERA");
        }

        if (start.isChecked()){
            Arm.setText("STOP MOTORS");


        }else{
            Arm.setText("ARM MOTORS");
        }
        Socket_AsyncTask cmd_Change_Servo = new Socket_AsyncTask();
        cmd_Change_Servo.execute();

    }

    public void addTouchListener() {
        image = findViewById(com.bluedot.modelctrackpad.R.id.imageView);
        imagev = findViewById(com.bluedot.modelctrackpad.R.id.VertPad);
        verticalBar = findViewById(com.bluedot.modelctrackpad.R.id.VerticalBar);
        joystick = findViewById(com.bluedot.modelctrackpad.R.id.Joystick);
        //unifying the droids:



        image.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int Width = image.getWidth();
                int Height = image.getHeight();

                fx = 0;
                fx = (event.getX()-(Width/2))/(Width/2);
                fy = 0;
                fy = ((Height/2)-event.getY())/(Height/2);

                // Move the joystick to follow the finger, keeping its center within the trackpad.
                float maxOffsetX = Width / 2f;
                float maxOffsetY = Height / 2f;
                float offsetX = event.getX() - Width / 2f;
                float offsetY = event.getY() - Height / 2f;
                joystick.setTranslationX(Math.max(-maxOffsetX, Math.min(maxOffsetX, offsetX)));
                joystick.setTranslationY(Math.max(-maxOffsetY, Math.min(maxOffsetY, offsetY)));

                switch (event.getActionMasked()){
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        // Finger lifted (or gesture interrupted): stop thrust and
                        // return the joystick to its default position.
                        fx=0;
                        fy=0;
                        joystick.setTranslationX(0);
                        joystick.setTranslationY(0);

                }

                Socket_AsyncTask cmd_Change_Servo = new Socket_AsyncTask();
                cmd_Change_Servo.execute();
                readings = makeCommands().split(",");

                //textView.setText(makeCommands());
                LeftReadout.setText(readings[0]);
                RightReadout.setText(readings[1]);
                VertReadout.setText(readings[2]);
                CamReadout.setText(readings[3]);
                return true;
            }
        });

        imagev.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int VHeight = imagev.getHeight();

                zeta = ((VHeight/2)-event.getY())/(VHeight/2);

                // Slide the bar vertically to follow the finger, keeping it within the pad.
                float maxOffset = (VHeight - verticalBar.getHeight()) / 2f;
                float offset = event.getY() - VHeight / 2f;
                verticalBar.setTranslationY(Math.max(-maxOffset, Math.min(maxOffset, offset)));

                switch (event.getActionMasked()){
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        // Finger lifted (or gesture interrupted): stop vertical thrust
                        // and return the bar to its default position. The dog's slider
                        // (body height) stays where it was left instead.
                        if (!Vehicle.current().verticalSliderStays()) {
                            zeta=0;
                            verticalBar.setTranslationY(0);
                        }

                }

                Socket_AsyncTask cmd_Change_Servo = new Socket_AsyncTask();
                cmd_Change_Servo.execute();
                readings = makeCommands().split(",");

                //textView.setText(makeCommands());
                LeftReadout.setText(readings[0]);
                RightReadout.setText(readings[1]);
                VertReadout.setText(readings[2]);
                CamReadout.setText(readings[3]);
                //textView.setText(String.valueOf(zeta));
                return true;
            }
        });
    }


    public static class Socket_AsyncTask extends AsyncTask<Void,Void,Void>
    {
        Socket socket;
        @Override
        protected Void doInBackground(Void... params){
            // Paused while another page (button control, SETUP) is open: nothing would be
            // sent, and connecting anyway queues up attempts that delay later commands.
            if ("ABORT".equals(Transmit)) {
                return null;
            }
            try{
                Vehicle vehicle = Vehicle.current();
                InetAddress inetAddress = InetAddress.getByName(vehicle.host);
                socket = new Socket();
                socket.connect(new InetSocketAddress(inetAddress, vehicle.controlPort), CONNECT_TIMEOUT_MS);
                DataOutputStream dataOutputStream = new DataOutputStream(socket.getOutputStream());


                if (armed & Transmit=="GO"){
                    dataOutputStream.writeBytes(makeCommands());
                    //dataOutputStream.write(TestInt);
                    dataOutputStream.close();
                    socket.close();
                }
                if(Transmit=="GO"){
                    dataOutputStream.writeBytes("0,0,0,"+makeCommands().split(",")[3]);
                    //dataOutputStream.write(TestInt);
                    dataOutputStream.close();
                    socket.close();
                }
                if(Transmit=="ABORT"){
                    socket.close();
                }

            }catch (UnknownHostException e){e.printStackTrace();}catch (IOException e){e.printStackTrace();}
            return null;
        }
    }

    //Recording:


    public void actionBtnReload() {
        if (isRecording) {
            btn_action.setText("Stop Recording");
        } else {
            btn_action.setText("Start Recording");
        }

    }


    public void onToggleScreenShare() {
        if (!isRecording) {
            initRecorder();
            shareScreen();
        } else {
            mMediaRecorder.stop();
            mMediaRecorder.reset();
            stopScreenSharing();
        }
    }

    private void shareScreen() {
        if (mMediaProjection == null) {
            startActivityForResult(mProjectionManager.createScreenCaptureIntent(), REQUEST_CODE);
            return;
        }
        mVirtualDisplay = createVirtualDisplay();
        mMediaRecorder.start();
        isRecording = true;
        actionBtnReload();
    }

    private VirtualDisplay createVirtualDisplay() {
        return mMediaProjection.createVirtualDisplay("MainActivity", DISPLAY_WIDTH, DISPLAY_HEIGHT, mScreenDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, mMediaRecorder.getSurface(), null, null);
    }

    private void initRecorder() {
        try {

            mMediaRecorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            mMediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); //THREE_GPP
            mMediaRecorder.setOutputFile(Environment.getExternalStorageDirectory() + "/ModelcVideo.mp4");
            mMediaRecorder.setVideoSize(DISPLAY_WIDTH, DISPLAY_HEIGHT);
            mMediaRecorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            mMediaRecorder.setVideoEncodingBitRate(512 * 1000);
            mMediaRecorder.setVideoFrameRate(16); // 30
            mMediaRecorder.setVideoEncodingBitRate(3000000);
            int rotation = getWindowManager().getDefaultDisplay().getRotation();
            int orientation = ORIENTATIONS.get(rotation + 90);
            mMediaRecorder.setOrientationHint(orientation);
            mMediaRecorder.prepare();
        } catch (IOException e) {
            e.printStackTrace();
        }catch(IllegalStateException e){
            e.printStackTrace();
        }
    }



    private void stopScreenSharing() {
        if (mVirtualDisplay == null) {
            return;
        }
        mVirtualDisplay.release();
        destroyMediaProjection();
        isRecording = false;
        actionBtnReload();
    }



    private void destroyMediaProjection() {
        if (mMediaProjection != null) {
            mMediaProjection.unregisterCallback(mMediaProjectionCallback);
            mMediaProjection.stop();
            mMediaProjection = null;
        }
        Log.i(TAG, "MediaProjection Stopped");
    }



    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CODE) {
            Log.e(TAG, "Unknown request code: " + requestCode);
            return;
        }
        if (resultCode != RESULT_OK) {
            Toast.makeText(this, "Screen Cast Permission Denied", Toast.LENGTH_SHORT).show();
            isRecording = false;
            actionBtnReload();
            return;
        }
        mMediaProjectionCallback = new MediaProjectionCallback();
        mMediaProjection = mProjectionManager.getMediaProjection(resultCode, data);
        mMediaProjection.registerCallback(mMediaProjectionCallback, null);
        mVirtualDisplay = createVirtualDisplay();
        mMediaRecorder.start();
        isRecording = true;
        actionBtnReload();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String permissions[], @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case REQUEST_PERMISSION_KEY:
            {
                if ((grantResults.length > 0) && (grantResults[0] + grantResults[1]) == PackageManager.PERMISSION_GRANTED) {
                    onToggleScreenShare();
                } else {
                    isRecording = false;
                    actionBtnReload();
                }
                return;
            }
        }
    }





    private class MediaProjectionCallback extends MediaProjection.Callback {
        @Override
        public void onStop() {
            if (isRecording) {
                isRecording = false;
                actionBtnReload();
                mMediaRecorder.stop();
                mMediaRecorder.reset();
            }
            mMediaProjection = null;
            stopScreenSharing();
        }
    }



    @Override
    public void onDestroy() {
        super.onDestroy();
        destroyMediaProjection();
    }
}