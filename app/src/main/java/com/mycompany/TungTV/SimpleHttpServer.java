
package com.mycompany.TungTV;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.database.Cursor;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.StringTokenizer;

public class SimpleHttpServer implements Runnable {
    private ServerSocket serverSocket;
    private final int port;
    private final Uri videoUri;
    private final Context context;
    private volatile boolean isRunning = true;
    private long fileSize = -1;

    public SimpleHttpServer(Context context, Uri videoUri, int port) {
        this.context = context;
        this.videoUri = videoUri;
        this.port = port;
        this.fileSize = getFileSize(context, videoUri);
    }

    public void stop() {
        isRunning = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        try {
            serverSocket = new ServerSocket(port);
            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                handleRequest(clientSocket);
            }
        } catch (IOException e) {
            if (isRunning) e.printStackTrace();
        }
    }

    private void handleRequest(final Socket client) {
        new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        InputStream reader = client.getInputStream();
                        String requestLine = readLine(reader);

                        if (requestLine == null || requestLine.isEmpty()) {
                            client.close();
                            return;
                        }

                        String rangeHeader = null;
                        String line;
                        while ((line = readLine(reader)) != null && !line.isEmpty()) {
                            if (line.toLowerCase().startsWith("range: bytes=")) {
                                rangeHeader = line.substring("range: bytes=".length());
                            }
                        }

                        if (fileSize == -1) {
                            sendError(client.getOutputStream(), 500, "Internal Server Error", "Could not determine file size.");
                            return;
                        }

                        long start = 0;
                        long end = fileSize - 1;

                        if (rangeHeader != null) {
                            if (rangeHeader.endsWith("-")) {
                                start = Long.parseLong(rangeHeader.substring(0, rangeHeader.length() - 1));
                            } else {
                                
                            }
                        }

                        long contentLength = end - start + 1;
                        String status = (rangeHeader != null) ? "206 Partial Content" : "200 OK";

                        // HTTP Başlıklarını Gönder
                        OutputStream outputStream = client.getOutputStream();
                        PrintWriter writer = new PrintWriter(outputStream);
                        writer.println("HTTP/1.1 " + status);
                        writer.println("Content-Type: video/mp4");
                        writer.println("Content-Length: " + contentLength);
                        writer.println("Accept-Ranges: bytes");
                        if (rangeHeader != null) {
                            writer.println("Content-Range: bytes " + start + "-" + end + "/" + fileSize);
                        }
                        writer.println();
                        writer.flush();

                        // Video data
                        streamData(outputStream, start, contentLength);

                    } catch (Exception e) {
                      
                    } finally {
                        try {
                            client.close();
                        } catch (IOException e) {}
                    }
                }
            }).start();
    }

    private void streamData(OutputStream out, long start, long length) throws IOException {
        InputStream fis = null;
        try {
            fis = context.getContentResolver().openInputStream(videoUri);
            if (fis == null) throw new IOException("Could not open Uri.");

            fis.skip(start);
            byte[] buffer = new byte[8192];
            long remaining = length;
            int bytesRead;
            while (remaining > 0 && (bytesRead = fis.read(buffer, 0, (int) Math.min(buffer.length, remaining))) != -1) {
                out.write(buffer, 0, bytesRead);
                remaining -= bytesRead;
            }
            out.flush();
        } finally {
            if (fis != null) {
                fis.close();
            }
        }
    }

    private String readLine(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while((c = in.read()) != -1) {
            if (c == '\r') {
                continue;
            }
            if (c == '\n') {
                break;
            }
            sb.append((char)c);
        }
        return sb.toString();
    }

    private void sendError(OutputStream out, int code, String status, String message) throws IOException {
        PrintWriter writer = new PrintWriter(out);
        writer.println("HTTP/1.1 " + code + " " + status);
        writer.println("Content-Type: text/plain");
        writer.println();
        writer.println(message);
        writer.flush();
    }

    private long getFileSize(Context context, Uri uri) {
        Cursor cursor = context.getContentResolver().query(uri, null, null, null, null);
        if (cursor != null) {
            try {
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                cursor.moveToFirst();
                if (!cursor.isNull(sizeIndex)) {
                    return cursor.getLong(sizeIndex);
                }
            } finally {
                cursor.close();
            }
        }
        return -1;
    }
}
