package com.weidong.sudoku.network;

import android.util.Log;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;
import org.json.JSONObject;

public class WebSocketManager {
    private static final String TAG = "WebSocketManager";
    private WebSocket webSocket;
    private boolean isConnected = false;
    private WebSocketListener listener;
    private String url;

    public WebSocketManager(String url) {
        this.url = url;
    }

    public void connect() {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(url).build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                super.onOpen(webSocket, response);
                isConnected = true;
                if (listener != null) {
                    listener.onOpen(webSocket, response);
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                super.onMessage(webSocket, text);
                if (listener != null) {
                    listener.onMessage(webSocket, text);
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, ByteString bytes) {
                super.onMessage(webSocket, bytes);
                if (listener != null) {
                    listener.onMessage(webSocket, bytes);
                }
            }

            @Override
            public void onClosing(WebSocket webSocket, int code, String reason) {
                super.onClosing(webSocket, code, reason);
                isConnected = false;
                if (listener != null) {
                    listener.onClosing(webSocket, code, reason);
                }
            }

            // ✅ 完全兼容的onFailure实现
            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                isConnected = false;
                if (listener != null) {
                    // 创建一个可能为null的Response
                    Response safeResponse = response;
                    listener.onFailure(webSocket, t, safeResponse);
                }
            }
        });
    }

    // ✅ 添加通用的 send 方法
    public void send(String message) {
        if (isConnected && webSocket != null) {
            webSocket.send(message);
        } else {
            Log.e(TAG, "Cannot send message: WebSocket is not connected");
        }
    }

    // ✅ 保留特定的 sendReadyStatus 方法
    public void sendReadyStatus(String deviceId) {
        try {
            JSONObject json = new JSONObject();
            json.put("ID", deviceId);
            json.put("isReady", true);
            send(json.toString());
        } catch (Exception e) {
            Log.e(TAG, "Error creating ready status JSON", e);
        }
    }

    public void setListener(WebSocketListener listener) {
        this.listener = listener;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void disconnect() {
        if (webSocket != null) {
            webSocket.close(1000, "Client disconnected");
            webSocket = null;
            isConnected = false;
        }
    }
}