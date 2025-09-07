
package com.mycompany.TungTV;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private TextView ipAddressText, timeText;
    private VideoView videoView;
    private LinearLayout controlPanel;
    private SeekBar progressBar;
    private Button playPauseBtn;
    private AudioManager audioManager;

    private ServerSocket serverSocket;
    private Socket clientSocket;
    private String myIpAddress = "";
    private boolean isConnected = false;
    private Handler uiHandler = new Handler(Looper.getMainLooper());
    private int videoDuration = 0;
    private boolean isPlaying = false;
    private Thread serverThread, progressUpdaterThread;

    private final Handler controlsHandler = new Handler();
    private final Runnable hideControlsRunnable = new Runnable() { @Override public void run() { if (controlPanel != null) controlPanel.setVisibility(View.GONE); }};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        hideSystemUI();
        createUI();
        startServer();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) { super.onWindowFocusChanged(hasFocus); if (hasFocus) hideSystemUI(); }
    private void hideSystemUI() { getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN); }

    private void createUI() {
        FrameLayout mainLayout = new FrameLayout(this); mainLayout.setBackgroundColor(Color.BLACK);
        videoView = new VideoView(this); FrameLayout.LayoutParams videoParams = new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT); videoParams.gravity = Gravity.CENTER; videoView.setLayoutParams(videoParams); mainLayout.addView(videoView);
        mainLayout.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { toggleControlsVisibility(); }});
        ipAddressText = new TextView(this); ipAddressText.setTextColor(Color.WHITE); ipAddressText.setBackgroundColor(Color.parseColor("#80000000")); ipAddressText.setTextSize(20); ipAddressText.setPadding(20, 20, 20, 20); ipAddressText.setGravity(Gravity.CENTER); mainLayout.addView(ipAddressText);
        controlPanel = new LinearLayout(this); controlPanel.setOrientation(LinearLayout.VERTICAL); controlPanel.setBackgroundColor(Color.parseColor("#A0000000")); controlPanel.setGravity(Gravity.CENTER); controlPanel.setVisibility(View.GONE);
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); panelParams.gravity = Gravity.BOTTOM; mainLayout.addView(controlPanel, panelParams);
        LinearLayout timeAndSeekLayout = new LinearLayout(this); timeAndSeekLayout.setOrientation(LinearLayout.HORIZONTAL); timeAndSeekLayout.setGravity(Gravity.CENTER_VERTICAL); timeAndSeekLayout.setPadding(20, 10, 20, 10);
        timeText = new TextView(this); timeText.setTextColor(Color.WHITE); timeText.setText("00:00 / 00:00"); timeAndSeekLayout.addView(timeText);
        progressBar = new SeekBar(this); LinearLayout.LayoutParams seekParams = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f); seekParams.setMargins(20, 0, 20, 0); progressBar.setLayoutParams(seekParams); timeAndSeekLayout.addView(progressBar); controlPanel.addView(timeAndSeekLayout);
        LinearLayout buttonLayout = new LinearLayout(this); buttonLayout.setOrientation(LinearLayout.HORIZONTAL); buttonLayout.setGravity(Gravity.CENTER);
        Button rewindBtn = createControlButton("⏪ 10s"); playPauseBtn = createControlButton("▶"); Button forwardBtn = createControlButton("⏩ 10s");
        buttonLayout.addView(rewindBtn); buttonLayout.addView(playPauseBtn); buttonLayout.addView(forwardBtn); controlPanel.addView(buttonLayout);
        setContentView(mainLayout);
        videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { @Override public void onPrepared(MediaPlayer mp) { videoDuration = mp.getDuration(); progressBar.setMax(videoDuration); mp.start(); isPlaying = true; playPauseBtn.setText("⏸"); startProgressUpdater(); sendVideoReady(); }});
        videoView.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { @Override public void onCompletion(MediaPlayer mp) { isPlaying = false; playPauseBtn.setText("▶"); sendCommand("completed", null); }});
        progressBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { if(fromUser) { videoView.seekTo(progress); sendCommand("seek", progress); resetControlsTimer(); }} @Override public void onStartTrackingTouch(SeekBar seekBar) { controlsHandler.removeCallbacks(hideControlsRunnable); } @Override public void onStopTrackingTouch(SeekBar seekBar) { resetControlsTimer(); }});
        playPauseBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { togglePlayPause(); resetControlsTimer(); }});
        rewindBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { seekRelative(-10000); resetControlsTimer(); }});
        forwardBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { seekRelative(10000); resetControlsTimer(); }});
    }

    private void toggleControlsVisibility() { if (videoView.isPlaying() || videoView.canPause()) { if (controlPanel.getVisibility() == View.VISIBLE) { controlPanel.setVisibility(View.GONE); controlsHandler.removeCallbacks(hideControlsRunnable); } else { controlPanel.setVisibility(View.VISIBLE); resetControlsTimer(); }}}
    private void resetControlsTimer() { controlsHandler.removeCallbacks(hideControlsRunnable); controlsHandler.postDelayed(hideControlsRunnable, 5000); }
    private Button createControlButton(String text) { Button btn = new Button(this); btn.setText(text); btn.setTextColor(Color.WHITE); btn.setBackgroundColor(Color.TRANSPARENT); btn.setTextSize(20); return btn; }

    private void startServer() {
        serverThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
                        int ip = wm.getConnectionInfo().getIpAddress();
                        myIpAddress = String.format("%d.%d.%d.%d", (ip & 0xff), (ip >> 8 & 0xff), (ip >> 16 & 0xff), (ip >> 24 & 0xff));
                        uiHandler.post(new Runnable() {@Override public void run() {ipAddressText.setText("CONNECT TO THIS ADDRESS:\n" + myIpAddress);}});
                    } catch (Exception e) {
                        uiHandler.post(new Runnable() {@Override public void run() {ipAddressText.setText("Unable to get IP address. Are you connected to WiFi?");}});
                    }
                    try {
                        serverSocket = new ServerSocket(8888);
                        while (!Thread.currentThread().isInterrupted()) {
                            clientSocket = serverSocket.accept(); isConnected = true;
                            uiHandler.post(new Runnable() {@Override public void run() {ipAddressText.setVisibility(View.GONE);}});
                            handleClientConnection();
                        }
                    } catch (IOException e) {}
                }
            });
        serverThread.start();
    }

    private void handleClientConnection() { new Thread(new Runnable() { @Override public void run() { try { BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream())); String message; while (isConnected && (message = reader.readLine()) != null) processReceivedCommand(message); } catch (IOException e) {} finally { onDisconnected(); } } }).start(); }

    private void onDisconnected() {
        isConnected = false;
        uiHandler.post(new Runnable() {
                @Override
                public void run() {
                    videoView.stopPlayback(); controlPanel.setVisibility(View.GONE);
                    ipAddressText.setText("Connection lost. Can be reconnected.\nIP: " + myIpAddress);
                    ipAddressText.setVisibility(View.VISIBLE);
                }
            });
    }

    private void processReceivedCommand(final String message) {
        try {
            final JSONObject json = new JSONObject(message);
            final String command = json.getString("command");
            uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            switch (command) {
                                case "play": videoView.setVideoURI(Uri.parse(json.getString("url"))); break;
                                case "pause": if(videoView.isPlaying()) videoView.pause(); isPlaying = false; playPauseBtn.setText("▶"); break;
                                case "resume": if(!videoView.isPlaying()) videoView.start(); isPlaying = true; playPauseBtn.setText("⏸"); break;
                                case "seek": videoView.seekTo(json.getInt("value")); break;
                                case "volume":
                                    int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                                    int newVolume = json.getInt("value");
                                    if (newVolume > maxVolume) newVolume = maxVolume;
                                    if (newVolume < 0) newVolume = 0;
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0);
                                    break;
                            }
                        } catch (JSONException e) { e.printStackTrace(); }
                    }
                });
        } catch (JSONException e) { e.printStackTrace(); }
    }

    private void sendCommand(final String command, final Object value) { if(!isConnected) return; new Thread(new Runnable() { @Override public void run() { try { JSONObject json = new JSONObject(); json.put("command", command); if (value != null) json.put("value", value); PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true); writer.println(json.toString()); } catch (Exception e) { onDisconnected(); } } }).start(); }
    private void sendVideoReady() { if(!isConnected) return; new Thread(new Runnable() { @Override public void run() { try { JSONObject json = new JSONObject(); json.put("command", "ready"); json.put("duration", videoDuration); int currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC); int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC); json.put("currentVolume", currentVolume); json.put("maxVolume", maxVolume); PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true); writer.println(json.toString()); } catch (Exception e) { onDisconnected(); } } }).start(); }

    private void startProgressUpdater() {
        if(progressUpdaterThread != null) progressUpdaterThread.interrupt();
        progressUpdaterThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    while(isPlaying) {
                        try {
                            final int currentPosition = videoView.getCurrentPosition();
                            uiHandler.post(new Runnable() { @Override public void run() { progressBar.setProgress(currentPosition); timeText.setText(formatTime(currentPosition) + " / " + formatTime(videoDuration)); }});
                            JSONObject syncJson = new JSONObject(); syncJson.put("command", "sync"); syncJson.put("position", currentPosition); syncJson.put("playing", isPlaying);
                            PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true); writer.println(syncJson.toString());
                            Thread.sleep(1000);
                        } catch (Exception e) { break; }
                    }
                }
            });
        progressUpdaterThread.start();
    }

    private void togglePlayPause() { if (isPlaying) { videoView.pause(); sendCommand("pause", null); playPauseBtn.setText("▶"); } else { videoView.start(); sendCommand("resume", null); playPauseBtn.setText("⏸"); } isPlaying = !isPlaying; if (isPlaying) startProgressUpdater(); }
    private void seekRelative(int ms) { int newPosition = videoView.getCurrentPosition() + ms; if (newPosition < 0) newPosition = 0; if (newPosition > videoDuration) newPosition = videoDuration; videoView.seekTo(newPosition); sendCommand("seek", newPosition); }
    private String formatTime(int ms) { int totalSeconds = ms / 1000; int seconds = totalSeconds % 60; int minutes = (totalSeconds / 60) % 60; int hours = totalSeconds / 3600; if (hours > 0) return String.format("%d:%02d:%02d", hours, minutes, seconds); else return String.format("%02d:%02d", minutes, seconds); }
    @Override protected void onDestroy() { super.onDestroy(); if (serverThread != null) serverThread.interrupt(); if (progressUpdaterThread != null) progressUpdaterThread.interrupt(); try { if (clientSocket != null) clientSocket.close(); if (serverSocket != null) serverSocket.close(); } catch (IOException e) {} }
}
