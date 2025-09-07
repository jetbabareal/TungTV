
package com.mycompany.TungTV;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Binder;
import android.os.IBinder;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import org.json.JSONObject;

public class ServerService extends Service {
    private final IBinder binder = new LocalBinder();

    private Socket clientSocket;
    private SimpleHttpServer httpServer;
    private Thread httpThread, clientListenerThread;

    
    public static final String ACTION_UPDATE_UI = "com.mycompany.BombardinoTV.UPDATE_UI";

    public class LocalBinder extends Binder {
        ServerService getService() {
            return ServerService.this;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    public boolean isConnected() {
        return clientSocket != null && clientSocket.isConnected() && !clientSocket.isClosed();
    }

    public void connect(final String ip, final Uri videoUri) {
        new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        clientSocket = new Socket(ip, 8888);
                        postToUi("status", "Connection successful. Starting video...");
                        startHttpServerAndPlay(videoUri);
                        listenToClient();
                        postToUi("connected", null);
                    } catch (IOException e) {
                        postToUi("error", "Connection error: " + e.getMessage());
                    }
                }
            }).start();
    }

    public void disconnect() {
        stopHttpServer();
        if (clientListenerThread != null) clientListenerThread.interrupt();
        try { if (clientSocket != null) clientSocket.close(); } catch (IOException e) {}
        clientSocket = null;
        if (isConnected()) { 
            postToUi("disconnected", null);
        }
    }

    private void listenToClient() {
        clientListenerThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                        String message;
                        while (isConnected() && (message = reader.readLine()) != null) {
                            postToUi("message", message);
                        }
                    } catch (IOException e) {} 
                    finally { disconnect(); }
                }
            });
        clientListenerThread.start();
    }

    private void startHttpServerAndPlay(Uri videoUri) {
        stopHttpServer();
        httpServer = new SimpleHttpServer(this, videoUri, 8080);
        httpThread = new Thread(httpServer);
        httpThread.start();

        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        int ip = wm.getConnectionInfo().getIpAddress();
        String ipAddress = String.format("%d.%d.%d.%d", (ip & 0xff), (ip >> 8 & 0xff), (ip >> 16 & 0xff), (ip >> 24 & 0xff));
        String videoUrl = "http://" + ipAddress + ":8080";

        sendCommand("play", videoUrl);
    }

    private void stopHttpServer() {
        if (httpServer != null) httpServer.stop();
        if (httpThread != null) httpThread.interrupt();
    }

    public void sendCommand(final String command, final Object value) {
        if(!isConnected()) return;
        new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        JSONObject json = new JSONObject();
                        json.put("command", command);
                        if (value != null) {
                            if (command.equals("seek") || command.equals("volume")) {
                                json.put("value", value);
                            } else {
                                json.put("url", value.toString());
                            }
                        }
                        PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true);
                        writer.println(json.toString());
                    } catch (Exception e) {
                        disconnect();
                    }
                }
            }).start();
    }

    
    private void postToUi(String key, String value) {
        Intent intent = new Intent(ACTION_UPDATE_UI);
        intent.putExtra("key", key);
        if (value != null) {
            intent.putExtra("value", value);
        }
        sendBroadcast(intent);
    }

    @Override
    public void onDestroy() {
        disconnect();
        super.onDestroy();
    }
}
