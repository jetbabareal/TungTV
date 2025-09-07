
package com.mycompany.TungTV;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import org.json.JSONException;
import org.json.JSONObject;
import android.graphics.Color;
import java.io.File;

public class ServerActivity extends Activity {
    private TextView statusText, positionText, selectedFileText;
    private EditText clientIpInput;
    private Button connectBtn, playPauseBtn, rewindBtn, forwardBtn, selectFileBtn, stopBtn;
    private SeekBar controlSeekBar, volumeSeekBar;
    private LinearLayout controlsLayout;

    private Uri selectedVideoUri;
    private int videoDuration = 0;
    private boolean isPlaying = false;
    private SharedPreferences prefs;

    private ServerService serverService;
    private boolean isServiceBound = false;

    private static final int FILE_PICK_REQUEST_CODE = 1001;
    private static final String PREFS_NAME = "BombardinoPrefs";
    private static final String KEY_LAST_IP = "lastIP";

    private BroadcastReceiver uiUpdateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String key = intent.getStringExtra("key");
            String value = intent.getStringExtra("value");
            handleServiceMessage(key, value);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createUI();
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        loadLastIp();
        setInitialUIState();
        Intent intent = new Intent(this, ServerService.class);
        startService(intent);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(uiUpdateReceiver, new IntentFilter(ServerService.ACTION_UPDATE_UI));
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(uiUpdateReceiver);
    }

    private void createUI() {
        
        LinearLayout mainLayout = new LinearLayout(this); mainLayout.setOrientation(LinearLayout.VERTICAL); mainLayout.setPadding(20,20,20,20);
        LinearLayout connectLayout = new LinearLayout(this);
        clientIpInput = new EditText(this); clientIpInput.setHint("Client IP"); clientIpInput.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        connectBtn = new Button(this); connectBtn.setText("CONNECT");
        connectLayout.addView(clientIpInput); connectLayout.addView(connectBtn); mainLayout.addView(connectLayout);
        statusText = new TextView(this); statusText.setPadding(0,10,0,10); statusText.setGravity(Gravity.CENTER);
        mainLayout.addView(statusText);
        selectFileBtn = new Button(this); selectFileBtn.setText("SELECT VIDEO"); mainLayout.addView(selectFileBtn);
        selectedFileText = new TextView(this); selectedFileText.setPadding(0, 20, 0, 20); selectedFileText.setGravity(Gravity.CENTER);
        mainLayout.addView(selectedFileText);
        controlsLayout = new LinearLayout(this); controlsLayout.setOrientation(LinearLayout.VERTICAL);
        controlsLayout.setBackgroundColor(Color.parseColor("#222222"));
        controlsLayout.setPadding(15, 15, 15, 15);
        positionText = new TextView(this); positionText.setGravity(Gravity.CENTER); positionText.setTextColor(Color.WHITE);
        controlsLayout.addView(positionText);
        controlSeekBar = new SeekBar(this); controlsLayout.addView(controlSeekBar);
        LinearLayout buttonLayout = new LinearLayout(this); buttonLayout.setGravity(Gravity.CENTER);
        rewindBtn = new Button(this); rewindBtn.setText("⏪");
        playPauseBtn = new Button(this); playPauseBtn.setText("⏯");
        forwardBtn = new Button(this); forwardBtn.setText("⏩");
        buttonLayout.addView(rewindBtn); buttonLayout.addView(playPauseBtn); buttonLayout.addView(forwardBtn);
        controlsLayout.addView(buttonLayout);
        TextView volumeText = new TextView(this); volumeText.setText("Audio Control"); volumeText.setGravity(Gravity.CENTER); volumeText.setPadding(0,20,0,5); volumeText.setTextColor(Color.WHITE);
        controlsLayout.addView(volumeText);
        volumeSeekBar = new SeekBar(this); controlsLayout.addView(volumeSeekBar);
        stopBtn = new Button(this); stopBtn.setText("STOP ⏹"); stopBtn.setBackgroundColor(Color.parseColor("#AA2222")); stopBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(-1,-2); stopParams.setMargins(0,40,0,0);
        stopBtn.setLayoutParams(stopParams);
        controlsLayout.addView(stopBtn);
        mainLayout.addView(controlsLayout);
        setContentView(mainLayout);

        
        connectBtn.setOnClickListener(new View.OnClickListener() {@Override public void onClick(View v) {connect();}});
        selectFileBtn.setOnClickListener(new View.OnClickListener() {@Override public void onClick(View v) {openFilePicker();}});
        controlSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean u) { if(u) positionText.setText(formatTime(p) + " / " + formatTime(videoDuration)); }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) { if (isServiceBound) serverService.sendCommand("seek", s.getProgress()); }
            });
        playPauseBtn.setOnClickListener(new View.OnClickListener() {@Override public void onClick(View v) {togglePlayPause();}});
        rewindBtn.setOnClickListener(new View.OnClickListener() {@Override public void onClick(View v) { if (isServiceBound) serverService.sendCommand("seek", controlSeekBar.getProgress() - 10000);}});
        forwardBtn.setOnClickListener(new View.OnClickListener() {@Override public void onClick(View v) { if (isServiceBound) serverService.sendCommand("seek", controlSeekBar.getProgress() + 10000);}});

        stopBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (isServiceBound) {
                        serverService.disconnect();
                    }
                    
                    resetUIToDisconnectedState();
                }
            });

        volumeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean u) { if(u && isServiceBound) serverService.sendCommand("volume", p); }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
    }

    private void setInitialUIState() {
        connectBtn.setEnabled(false);
        controlsLayout.setVisibility(View.GONE);
        selectedFileText.setText("");
        statusText.setText("Please select a video");
    }

    private void resetUIToDisconnectedState() {
        controlsLayout.setVisibility(View.GONE);
        connectBtn.setText("CONNECT");
        connectBtn.setEnabled(selectedVideoUri != null);
        selectFileBtn.setEnabled(true);
        statusText.setText("Connection lost. You can select a new video.");
        positionText.setText("00:00 / 00:00");
        controlSeekBar.setProgress(0);
       
    }

    public void handleServiceMessage(String key, String value) {
        if(key == null) return;
        switch (key) {
            case "status": statusText.setText(value); break;
            case "error":
                statusText.setText(value);
                connectBtn.setText("CONNECT");
                connectBtn.setEnabled(selectedVideoUri != null);
                break;
            case "connected":
                connectBtn.setText("CONNECTED");
                connectBtn.setEnabled(false);
                selectFileBtn.setEnabled(false);
                controlsLayout.setVisibility(View.VISIBLE);
                break;
            case "disconnected":
                
                resetUIToDisconnectedState();
                break;
            case "message": processClientMessage(value); break;
        }
    }

    private void processClientMessage(final String message) {
        try {
            final JSONObject json = new JSONObject(message);
            final String command = json.getString("command");
            switch (command) {
                case "ready":
                    videoDuration = json.getInt("duration");
                    controlSeekBar.setMax(videoDuration);
                    volumeSeekBar.setMax(json.getInt("maxVolume"));
                    volumeSeekBar.setProgress(json.getInt("currentVolume"));
                    statusText.setText("Playing...");
                    break;
                case "sync":
                    int pos = json.getInt("position");
                    isPlaying = json.getBoolean("playing");
                    if (!controlSeekBar.isPressed()) controlSeekBar.setProgress(pos);
                    positionText.setText(formatTime(pos) + " / " + formatTime(videoDuration));
                    playPauseBtn.setText(isPlaying ? "⏸" : "▶");
                    break;
                case "completed":
                  
                    if(isServiceBound) {
                        serverService.disconnect();
                    }
                    resetUIToDisconnectedState();
                    statusText.setText("Video completed. You can select a new video.");
                    break;
            }
        } catch (JSONException e) {e.printStackTrace();}
    }

    private void connect() {
        String ip = clientIpInput.getText().toString().trim();
        if (ip.isEmpty() || selectedVideoUri == null) { statusText.setText("Önce IP girin ve video seçin!"); return; }
        if (isServiceBound) {
            saveLastIp(ip);
            connectBtn.setText("BAĞLANIYOR...");
            connectBtn.setEnabled(false);
            serverService.connect(ip, selectedVideoUri);
        }
    }

    private void togglePlayPause() {
        if (!isServiceBound) return;
        isPlaying = !isPlaying;
        playPauseBtn.setText(isPlaying ? "⏸" : "▶");
        serverService.sendCommand(isPlaying ? "resume" : "pause", null);
    }

    private void saveLastIp(String ip) { prefs.edit().putString(KEY_LAST_IP, ip).apply(); }
    private void loadLastIp() { clientIpInput.setText(prefs.getString(KEY_LAST_IP, "")); }

    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName className, IBinder service) {
            ServerService.LocalBinder binder = (ServerService.LocalBinder) service;
            serverService = binder.getService();
            isServiceBound = true;
            if (serverService.isConnected()) {
                handleServiceMessage("connected", null);
            }
        }
        @Override
        public void onServiceDisconnected(ComponentName arg0) {
            isServiceBound = false;
        }
    };

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isServiceBound) {
            unbindService(serviceConnection);
            isServiceBound = false;
        }
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("video/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(intent, "Select Video"), FILE_PICK_REQUEST_CODE);
        } catch (android.content.ActivityNotFoundException ex) {
            statusText.setText("Please install a file manager app.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_PICK_REQUEST_CODE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            this.selectedVideoUri = data.getData();
            selectedFileText.setText("Selected: " + getFileNameFromUri(this, this.selectedVideoUri));
            connectBtn.setEnabled(true);
            statusText.setText("Ready to connect.");
        }
    }

    private String getFileNameFromUri(Context context, Uri uri) {
        String fileName = "Unknown Video";
        if ("content".equals(uri.getScheme())) {
            Cursor cursor = context.getContentResolver().query(uri, null, null, null, null);
            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        if (nameIndex != -1) {
                            fileName = cursor.getString(nameIndex);
                        }
                    }
                } finally {
                    cursor.close();
                }
            }
        } else if ("file".equals(uri.getScheme())) {
            fileName = new File(uri.getPath()).getName();
        }
        return fileName;
    }

    private String formatTime(int ms) {
        int totalSeconds = ms / 1000;
        int seconds = totalSeconds % 60;
        int minutes = (totalSeconds / 60) % 60;
        int hours = totalSeconds / 3600;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%02d:%02d", minutes, seconds);
        }
    }
}
