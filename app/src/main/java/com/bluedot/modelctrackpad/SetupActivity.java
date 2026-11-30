package com.bluedot.modelctrackpad;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * SETUP page for the robot dog (MODEL G): shows and edits the neutral pulse of each joint.
 *
 * <p>Talks to the dog's sketch (Ralph_V4 or later) on the control port with one
 * newline-terminated message per connection:
 * <ul>
 *   <li>{@code CAL?} → {@code CAL,<8 pulses>}</li>
 *   <li>{@code CAL=<8 pulses>} → {@code CAL,<8 pulses>} once applied and saved,
 *       or {@code ERR,<reason>}</li>
 *   <li>{@code CAL_DEFAULT} → {@code CAL,<8 pulses>} after going back to the
 *       sketch's leg table values and saving them</li>
 * </ul>
 * Pulse order: FL shoulder, FL elbow, FR shoulder, FR elbow, RL shoulder, RL elbow,
 * RR shoulder, RR elbow, in microseconds.
 *
 * <p>MainActivity pauses joystick commands while this page is open; closing it resumes them.
 */
public class SetupActivity extends AppCompatActivity {

    /** Must match CAL_MIN_US / CAL_MAX_US in the sketch. */
    private static final int MIN_US = 500;
    private static final int MAX_US = 2500;
    private static final int TIMEOUT_MS = 3000;

    private static final String[] LEG_NAMES = {"FL", "FR", "RL", "RR"};
    private static final int[] PANEL_IDS = {
            R.id.PanelFL, R.id.PanelFR, R.id.PanelRL, R.id.PanelRR};

    /** Fields in protocol order: FL shoulder, FL elbow, FR shoulder, ... */
    private final EditText[] fields = new EditText[8];
    private TextView status;
    private Button reloadButton;
    private Button defaultsButton;
    private Button sendButton;

    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final Handler mainThread = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        for (int i = 0; i < 4; i++) {
            View panel = findViewById(PANEL_IDS[i]);
            ((TextView) panel.findViewById(R.id.LegName)).setText(LEG_NAMES[i]);
            fields[2 * i] = panel.findViewById(R.id.ShoulderValue);
            fields[2 * i + 1] = panel.findViewById(R.id.ElbowValue);
        }
        status = findViewById(R.id.SetupStatus);
        reloadButton = findViewById(R.id.ReloadButton);
        defaultsButton = findViewById(R.id.DefaultsButton);
        sendButton = findViewById(R.id.SendButton);

        findViewById(R.id.BackButton).setOnClickListener(v -> finish());
        reloadButton.setOnClickListener(v -> loadFromDog());
        defaultsButton.setOnClickListener(v -> confirmResetToDefaults());
        sendButton.setOnClickListener(v -> sendToDog());

        loadFromDog();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (isFinishing()) {
            MainActivity.Transmit = "GO";  // resume joystick commands on the main page
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        network.shutdownNow();
    }

    private void loadFromDog() {
        exchange("CAL?", "Loaded the dog's current values.");
    }

    /** Asks first: this replaces the dog's current calibration with the sketch's leg table. */
    private void confirmResetToDefaults() {
        new AlertDialog.Builder(this)
                .setTitle("Reset to defaults?")
                .setMessage("The dog will go back to the neutral values in its sketch's leg table "
                        + "and save them, replacing its current calibration.")
                .setPositiveButton("RESET", (dialog, which) ->
                        exchange("CAL_DEFAULT", "Reset to the sketch's default values."))
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void sendToDog() {
        StringBuilder message = new StringBuilder("CAL=");
        for (int i = 0; i < fields.length; i++) {
            Integer value = parse(fields[i]);
            if (value == null) {
                fields[i].setError(MIN_US + "–" + MAX_US);
                fields[i].requestFocus();
                status.setText("Each value must be a whole number from " + MIN_US + " to " + MAX_US + " µs.");
                return;
            }
            if (i > 0) message.append(',');
            message.append(value);
        }
        exchange(message.toString(), "Sent. The dog is using these values and saves them for next time.");
    }

    private static Integer parse(EditText field) {
        try {
            int value = Integer.parseInt(field.getText().toString().trim());
            return (value >= MIN_US && value <= MAX_US) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Sends one message to the dog on a background thread and shows the reply. */
    private void exchange(final String message, final String successText) {
        final Vehicle vehicle = Vehicle.current();
        setBusy(true);
        status.setText("Contacting " + vehicle.name + "…");
        network.execute(() -> {
            String reply = null;
            String error = null;
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(vehicle.host, vehicle.controlPort), TIMEOUT_MS);
                socket.setSoTimeout(TIMEOUT_MS);
                OutputStream out = socket.getOutputStream();
                out.write((message + "\n").getBytes(StandardCharsets.US_ASCII));
                out.flush();
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                reply = in.readLine();
                if (reply == null) error = "the dog closed the connection without replying";
            } catch (IOException e) {
                error = e.getMessage();
            }
            final String finalReply = reply;
            final String finalError = error;
            mainThread.post(() -> showReply(finalReply, finalError, successText));
        });
    }

    private void showReply(String reply, String error, String successText) {
        if (isFinishing() || isDestroyed()) return;
        setBusy(false);
        if (error != null) {
            status.setText("Couldn't reach the dog (" + error + "). Check the tablet is on Ralph's "
                    + "Wi-Fi and the dog is running Ralph_V4 or later.");
            return;
        }
        String[] parts = reply.trim().split(",");
        if (parts[0].equals("CAL") && parts.length == 9) {
            for (int i = 0; i < 8; i++) {
                fields[i].setError(null);
                fields[i].setText(parts[i + 1].trim());
            }
            status.setText(successText);
        } else if (parts[0].equals("ERR")) {
            status.setText("The dog rejected the values: " + reply.substring(reply.indexOf(',') + 1));
        } else {
            status.setText("Unexpected reply from the dog: " + reply);
        }
    }

    private void setBusy(boolean busy) {
        for (Button button : new Button[]{reloadButton, defaultsButton, sendButton}) {
            button.setEnabled(!busy);
            button.setAlpha(busy ? 0.5f : 1f);
        }
    }
}
