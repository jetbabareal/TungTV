
package com.mycompany.TungTV;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import org.json.JSONObject;

public class PlayerService extends Service {
    private ServerSocket serverSocket;
    private Thread serverThread;
    private NsdManager nsdManager;
    private NsdManager.RegistrationListener registrationListener;
    private String serviceName;

    public static final String SERVICE_TYPE = "_tungtv._tcp.";
    public static final String TAG = "TungTV_PlayerService";
    public static final String ACTION_PLAYER_UPDATE = "com.mycompany.TungTV.PLAYER_UPDATE";

    @Override
    public void onCreate() {
        super.onCreate();
        nsdManager = (NsdManager) getSystemService(Context.NSD_SERVICE);
        startServer();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY; 
    }

    private void startServer() {
        serverThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                     
                        serverSocket = new ServerSocket(0);
                        
                        registerService(serverSocket.getLocalPort());

                       
                        while (!Thread.currentThread().isInterrupted()) {
                            try {
                                Socket clientSocket = serverSocket.accept();
                            
                                handleClient(clientSocket);
                            } catch (IOException e) {
                                if (Thread.currentThread().isInterrupted()) {
                                    Log.i(TAG, "Server socket stopped.");
                                    break;
                                }
                                Log.e(TAG, "Client error.", e);
                            }
                        }
                    } catch (IOException e) {
                        Log.e(TAG, "ServerSocket error.", e);
                    }
                }
            });
        serverThread.start();
    }

    private void handleClient(final Socket clientSocket) {
        
    }

    private void registerService(int port) {
        tearDownNsd(); 

        serviceName = Build.MANUFACTURER + " " + Build.MODEL;

        NsdServiceInfo serviceInfo = new NsdServiceInfo();
        serviceInfo.setServiceName(serviceName);
        serviceInfo.setServiceType(SERVICE_TYPE);
        serviceInfo.setPort(port);

        initializeRegistrationListener();
        nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, registrationListener);
            }

    private void initializeRegistrationListener() {
        registrationListener = new NsdManager.RegistrationListener() {
            @Override
            public void onServiceRegistered(NsdServiceInfo nsdServiceInfo) {
                serviceName = nsdServiceInfo.getServiceName();
                Log.d(TAG, "SUCCESS: Service: " + serviceName);
                
                postToUi("status", "Player is ready: " + serviceName);
            }

            @Override
            public void onRegistrationFailed(NsdServiceInfo serviceInfo, int errorCode) {
               postToUi("error", "Streaming failed on the network. Error: " + errorCode);
            }

            @Override
            public void onServiceUnregistered(NsdServiceInfo serviceInfo) {
                Log.i(TAG, "Service registration removed: " + serviceInfo.getServiceName());
            }

            @Override
            public void onUnregistrationFailed(NsdServiceInfo serviceInfo, int errorCode) {
                Log.e(TAG, "Failed to remove service registration: " + errorCode);
            }
        };
    }

    private void tearDownNsd() {
        if (registrationListener != null) {
            try {
                nsdManager.unregisterService(registrationListener);
                
            } catch (Exception e) {
                
            }
            registrationListener = null;
        }
    }

    private void postToUi(String key, String value) {
        Intent intent = new Intent(ACTION_PLAYER_UPDATE);
        intent.putExtra("key", key);
        if (value != null) {
            intent.putExtra("value", value);
        }
        sendBroadcast(intent);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        tearDownNsd();
        if (serverThread != null) {
            serverThread.interrupt();
        }
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                Log.e(TAG, "ServerSocket error.", e);
            }
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
