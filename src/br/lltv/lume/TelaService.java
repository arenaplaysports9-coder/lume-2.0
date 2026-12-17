package br.lltv.lume;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.util.DisplayMetrics;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

public class TelaService extends Service {
    public static int resultCode;
    public static Intent resultData;
    public static volatile boolean rodando = false;
    public static volatile String estado = "";

    private MediaProjection projecao;
    private VirtualDisplay display;
    private ImageReader leitor;
    private Thread fio;
    private WsClient ws;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "PARAR".equals(intent.getAction())) { parar(); return START_NOT_STICKY; }
        SharedPreferences prefs = getSharedPreferences("lume", MODE_PRIVATE);
        ws = new WsClient(prefs.getString("telaHost", Config.HOST_PADRAO),
                          prefs.getString("telaCodigo", ""));
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("tela", "Compartilhamento de tela", NotificationManager.IMPORTANCE_LOW));
        Intent pararIntent = new Intent(this, TelaService.class).setAction("PARAR");
        PendingIntent pi = PendingIntent.getService(this, 1, pararIntent, PendingIntent.FLAG_IMMUTABLE);
        Intent abrir = new Intent(this, MainActivity.class);
        PendingIntent pa = PendingIntent.getActivity(this, 2, abrir, PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "tela")
            .setContentTitle("Lume 2.0 compartilhando sua tela")
            .setContentText("A Lume está vendo sua tela. Toque em Parar quando terminar.")
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentIntent(pa)
            .addAction(new Notification.Action.Builder(null, "⏹ Parar", pi).build())
            .setOngoing(true).build();
        startForeground(1, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);

        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        projecao = mpm.getMediaProjection(resultCode, resultData);
        projecao.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() { parar(); }
        }, new Handler(Looper.getMainLooper()));

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int largura = 720;
        int altura = Math.max(2, Math.round(720f * dm.heightPixels / dm.widthPixels));
        leitor = ImageReader.newInstance(largura, altura, PixelFormat.RGBA_8888, 2);
        display = projecao.createVirtualDisplay("LumeTela", largura, altura, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, leitor.getSurface(), null, null);
        rodando = true;
        estado = "✅ Compartilhando sua tela com a Lume 2.0";
        fio = new Thread(() -> {
            while (rodando) {
                try {
                    Image img = leitor.acquireLatestImage();
                    if (img != null) {
                        byte[] jpeg = paraJpeg(img);
                        img.close();
                        if (jpeg != null && jpeg.length > 100) {
                            boolean ok = ws.enviar(jpeg);
                            estado = ok ? "✅ Compartilhando sua tela com a Lume 2.0"
                                        : "⚠️ Sem conexão no momento — tentando de novo…";
                        }
                    }
                    Thread.sleep(2000);
                } catch (InterruptedException e) { break; }
                  catch (Exception e) { try { Thread.sleep(2000); } catch (Exception ignored) {} }
            }
        });
        fio.setDaemon(true); fio.start();
        return START_STICKY;
    }

    private byte[] paraJpeg(Image img) {
        Image.Plane plano = img.getPlanes()[0];
        ByteBuffer buf = plano.getBuffer();
        int pixelStride = plano.getPixelStride();
        int rowStride = plano.getRowStride();
        int w = img.getWidth(), h = img.getHeight();
        int rowPadding = rowStride - pixelStride * w;
        Bitmap bmp = Bitmap.createBitmap(w + rowPadding / pixelStride, h, Bitmap.Config.ARGB_8888);
        bmp.copyPixelsFromBuffer(buf);
        Bitmap cortado = Bitmap.createBitmap(bmp, 0, 0, w, h);
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        cortado.compress(Bitmap.CompressFormat.JPEG, 65, saida);
        bmp.recycle(); cortado.recycle();
        return saida.toByteArray();
    }

    private void parar() {
        rodando = false;
        estado = "Compartilhamento parado.";
        try { if (display != null) display.release(); } catch (Exception ignored) {}
        try { if (leitor != null) leitor.close(); } catch (Exception ignored) {}
        try { if (projecao != null) projecao.stop(); } catch (Exception ignored) {}
        if (ws != null) ws.fechar();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override public void onDestroy() { rodando = false; if (ws != null) ws.fechar(); super.onDestroy(); }
}
