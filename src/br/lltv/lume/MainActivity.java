package br.lltv.lume;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;

public class MainActivity extends Activity {
    private static final int REQ_TELA = 10, REQ_FOTO = 11, REQ_ARQUIVO_WEB = 12;
    private SharedPreferences prefs;
    private LinearLayout raiz;
    private TextView estado;
    private WebView web;
    private EditText barraEndereco;
    private ValueCallback<Uri[]> arquivoCallback;
    private Handler handler = new Handler(Looper.getMainLooper());

    private static final String[][] FAVORITOS = {
        {"📺 Web TV", "https://weathered-wood-68dc.arenaplaysports9.workers.dev/"},
        {"📰 Notícias", "https://lltv-noticias.arenaplaysports9.workers.dev/"},
        {"🛠 Painel LLTV", "https://lltv-admin.arenaplaysports9.workers.dev/admin"},
        {"🎙 Estúdio", "https://lltv-estudio.arenaplaysports9.workers.dev/"},
        {"🚗 Despachante", "https://jpv-despachante.arenaplaysports9.workers.dev/"},
        {"📡 Roku local", "http://192.168.1.113"},
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("lume", MODE_PRIVATE);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        telaLogin();
    }

    // ---------- visual ----------
    private LinearLayout coluna() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(Color.parseColor("#111111"));
        l.setPadding(40, 48, 40, 40);
        return l;
    }
    private TextView titulo(String t, int tamanho) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(tamanho); v.setTextColor(Color.parseColor("#F5C518"));
        v.setGravity(Gravity.CENTER); v.setPadding(0, 0, 0, 28);
        return v;
    }
    private Button botao(String t, boolean destaque) {
        Button btn = new Button(this);
        btn.setText(t); btn.setTextSize(21); btn.setAllCaps(false);
        btn.setPadding(24, 36, 24, 36);
        btn.setBackgroundColor(destaque ? Color.parseColor("#F5C518") : Color.parseColor("#2A2A2A"));
        btn.setTextColor(destaque ? Color.BLACK : Color.WHITE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, 24); btn.setLayoutParams(p);
        return btn;
    }

    // ---------- login ----------
    private void telaLogin() {
        raiz = coluna();
        raiz.addView(titulo("✨ Lume 2.0", 36));
        boolean temSenha = prefs.contains("senhaHash");
        TextView info = new TextView(this);
        info.setText(temSenha ? "Digite sua senha para entrar." :
            "Primeiro acesso: crie uma senha sua para este aplicativo (mínimo 4 caracteres). Guarde bem.");
        info.setTextColor(Color.WHITE); info.setTextSize(18); info.setGravity(Gravity.CENTER);
        info.setPadding(0, 0, 0, 28);
        raiz.addView(info);
        EditText senha = new EditText(this);
        senha.setHint("Senha"); senha.setTextColor(Color.WHITE); senha.setHintTextColor(Color.GRAY);
        senha.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        senha.setTextSize(20); senha.setPadding(24, 32, 24, 32);
        raiz.addView(senha);
        estado = new TextView(this); estado.setTextColor(Color.parseColor("#FF6666"));
        estado.setTextSize(17); estado.setGravity(Gravity.CENTER); estado.setPadding(0, 16, 0, 16);
        raiz.addView(estado);
        Button entrar = botao(temSenha ? "Entrar" : "Criar senha e entrar", true);
        entrar.setOnClickListener(v -> {
            String s = senha.getText().toString();
            if (s.length() < 4) { estado.setText("Senha muito curta (mínimo 4)."); return; }
            String hash = sha256(s);
            if (!temSenha) { prefs.edit().putString("senhaHash", hash).apply(); telaPrincipal(); }
            else if (hash.equals(prefs.getString("senhaHash", ""))) telaPrincipal();
            else estado.setText("Senha incorreta. Tente de novo.");
        });
        raiz.addView(entrar);
        setContentView(new ScrollView(this) {{ addView(raiz); }});
    }

    private String sha256(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(("lume2:" + s).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) { return s; }
    }

    // ---------- tela principal ----------
    private void telaPrincipal() {
        raiz = coluna();
        raiz.addView(titulo("✨ Lume 2.0", 32));
        estado = new TextView(this);
        estado.setTextColor(Color.WHITE); estado.setTextSize(18); estado.setGravity(Gravity.CENTER);
        estado.setPadding(0, 0, 0, 28);
        raiz.addView(estado);

        Button conversar = botao("💬 Conversar com a Lume", true);
        conversar.setOnClickListener(v -> abrirNavegador("https://muse.ai/"));
        raiz.addView(conversar);

        Button compartilhar = botao("📱 Compartilhar minha tela", true);
        compartilhar.setOnClickListener(v -> pedirTela());
        raiz.addView(compartilhar);

        Button parar = botao("⏹ Parar de compartilhar", false);
        parar.setBackgroundColor(Color.parseColor("#CC2222")); parar.setTextColor(Color.WHITE);
        parar.setOnClickListener(v -> {
            startService(new Intent(this, TelaService.class).setAction("PARAR"));
            estado.setText("Compartilhamento parado.");
        });
        raiz.addView(parar);

        Button roku = botao("📡 Abrir Roku (TV local)", false);
        roku.setOnClickListener(v -> abrirNavegador("http://192.168.1.113"));
        raiz.addView(roku);

        Button navegar = botao("🌐 Navegador — abrir qualquer site", false);
        navegar.setOnClickListener(v -> abrirNavegador("https://lltv-noticias.arenaplaysports9.workers.dev/"));
        raiz.addView(navegar);

        Button configurar = botao("⚙ Configurar código da tela", false);
        configurar.setOnClickListener(v -> configurarTela(null));
        raiz.addView(configurar);

        Button foto = botao("🖼 Enviar foto / arquivo", false);
        foto.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(i, "Escolha a foto"), REQ_FOTO);
        });
        raiz.addView(foto);

        TextView nota = new TextView(this);
        nota.setText("Sem limite de uso. A tela só é compartilhada quando você toca em Compartilhar e autoriza; o botão Parar fica sempre aqui e na notificação.");
        nota.setTextColor(Color.LTGRAY); nota.setTextSize(15); nota.setGravity(Gravity.CENTER);
        raiz.addView(nota);
        setContentView(new ScrollView(this) {{ addView(raiz); }});
        atualizarEstado();
    }

    private void atualizarEstado() {
        if (estado != null && estado.getParent() != null) {
            estado.setText(TelaService.rodando ? TelaService.estado : "Olá, Arena! O que vamos fazer?");
            handler.postDelayed(this::atualizarEstado, 2000);
        }
    }

    private boolean temCodigoTela() {
        return !prefs.getString("telaCodigo", "").trim().isEmpty();
    }

    /** Código de sessão digitado pelo usuário (aceita colar o link inteiro com ?s=...). */
    private void configurarTela(Runnable depois) {
        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL); caixa.setPadding(48, 24, 48, 8);
        EditText campoCodigo = new EditText(this);
        campoCodigo.setHint("Código da sessão (ou cole o link de compartilhamento)");
        campoCodigo.setText(prefs.getString("telaCodigo", ""));
        caixa.addView(campoCodigo);
        EditText campoHost = new EditText(this);
        campoHost.setHint("Servidor da tela");
        campoHost.setText(prefs.getString("telaHost", Config.HOST_PADRAO));
        caixa.addView(campoHost);
        new AlertDialog.Builder(this)
            .setTitle("Configurar tela")
            .setMessage("O código fica guardado só neste aparelho e não vai no código-fonte do aplicativo.")
            .setView(caixa)
            .setPositiveButton("Salvar", (d, w) -> {
                String codigo = campoCodigo.getText().toString().trim();
                int i = codigo.indexOf("s=");
                if (i >= 0) {
                    codigo = codigo.substring(i + 2);
                    int fim = codigo.indexOf('&');
                    if (fim >= 0) codigo = codigo.substring(0, fim);
                }
                String host = campoHost.getText().toString().trim()
                    .replace("https://", "").replace("http://", "");
                int barra = host.indexOf('/');
                if (barra >= 0) host = host.substring(0, barra);
                prefs.edit().putString("telaCodigo", codigo.trim())
                    .putString("telaHost", host.isEmpty() ? Config.HOST_PADRAO : host).apply();
                if (estado != null) estado.setText("✅ Código da tela salvo neste aparelho.");
                if (depois != null && temCodigoTela()) depois.run();
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    private void pedirTela() {
        if (!temCodigoTela()) { configurarTela(this::pedirTela); return; }
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_TELA);
    }

    // ---------- navegador ----------
    private void abrirNavegador(String url) {
        LinearLayout tela = new LinearLayout(this);
        tela.setOrientation(LinearLayout.VERTICAL);
        tela.setBackgroundColor(Color.parseColor("#111111"));

        LinearLayout barra = new LinearLayout(this);
        barra.setOrientation(LinearLayout.HORIZONTAL); barra.setPadding(12, 12, 12, 4);
        Button voltar = miniBotao("⬅"); Button avancar = miniBotao("➡"); Button recarregar = miniBotao("🔄");
        barraEndereco = new EditText(this);
        barraEndereco.setHint("Digite um site… ex.: google.com");
        barraEndereco.setTextColor(Color.WHITE); barraEndereco.setHintTextColor(Color.GRAY);
        barraEndereco.setSingleLine(true); barraEndereco.setTextSize(16);
        barraEndereco.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        barraEndereco.setOnEditorActionListener((v, a, e) -> { irPara(barraEndereco.getText().toString()); return true; });
        Button ir = miniBotao("Ir");
        ir.setOnClickListener(v -> irPara(barraEndereco.getText().toString()));
        voltar.setOnClickListener(v -> { if (web.canGoBack()) web.goBack(); });
        avancar.setOnClickListener(v -> { if (web.canGoForward()) web.goForward(); });
        recarregar.setOnClickListener(v -> web.reload());
        barra.addView(voltar); barra.addView(avancar); barra.addView(recarregar);
        barra.addView(barraEndereco); barra.addView(ir);
        tela.addView(barra);

        HorizontalScrollView favScroll = new HorizontalScrollView(this);
        LinearLayout favs = new LinearLayout(this); favs.setOrientation(LinearLayout.HORIZONTAL);
        favs.setPadding(12, 4, 12, 8);
        Button inicio = miniBotao("🏠 Início");
        inicio.setOnClickListener(v -> telaPrincipal());
        favs.addView(inicio);
        for (String[] f : FAVORITOS) {
            Button fb = miniBotao(f[0]);
            String destino = f[1];
            fb.setOnClickListener(v -> web.loadUrl(destino));
            favs.addView(fb);
        }
        favScroll.addView(favs);
        tela.addView(favScroll);

        web = new WebView(this);
        web.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setBuiltInZoomControls(true); s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true); s.setUseWideViewPort(true);
        s.setAllowFileAccess(true); s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String u) {
                barraEndereco.setText(u);
            }
            @Override public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler, String host, String realm) {
                // Roku local: usuário rokudev, senha criada pelo Arena no modo desenvolvedor
                EditText campo = new EditText(MainActivity.this);
                campo.setHint("Senha do modo desenvolvedor da TV");
                campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Entrar na Roku (" + host + ")")
                    .setMessage("Usuário: rokudev")
                    .setView(campo)
                    .setPositiveButton("Entrar", (d, w) -> handler.proceed("rokudev", campo.getText().toString()))
                    .setNegativeButton("Cancelar", (d, w) -> handler.cancel())
                    .show();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                arquivoCallback = callback;
                Intent i = params.createIntent();
                try { startActivityForResult(i, REQ_ARQUIVO_WEB); return true; }
                catch (Exception e) { arquivoCallback = null; return false; }
            }
        });
        tela.addView(web);
        setContentView(tela);
        web.loadUrl(url);
    }

    private Button miniBotao(String t) {
        Button b = new Button(this);
        b.setText(t); b.setTextSize(15); b.setAllCaps(false);
        b.setBackgroundColor(Color.parseColor("#2A2A2A")); b.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(0, 0, 12, 0); b.setLayoutParams(p);
        b.setPadding(28, 20, 28, 20);
        return b;
    }

    private void irPara(String texto) {
        String u = texto.trim();
        if (u.isEmpty()) return;
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = (u.contains(".") && !u.contains(" ")) ? "https://" + u
                : "https://www.google.com/search?q=" + Uri.encode(u);
        }
        web.loadUrl(u);
    }

    // ---------- resultados ----------
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_TELA) {
            if (res == RESULT_OK && data != null) {
                TelaService.resultCode = res; TelaService.resultData = data;
                startForegroundService(new Intent(this, TelaService.class));
                Toast.makeText(this, "Compartilhando sua tela com a Lume 2.0", Toast.LENGTH_LONG).show();
            } else Toast.makeText(this, "Compartilhamento não autorizado.", Toast.LENGTH_SHORT).show();
        } else if (req == REQ_FOTO && res == RESULT_OK && data != null && data.getData() != null) {
            enviarFoto(data.getData());
        } else if (req == REQ_ARQUIVO_WEB) {
            if (arquivoCallback != null) {
                arquivoCallback.onReceiveValue(
                    res == RESULT_OK && data != null ? new Uri[]{data.getData()} : null);
                arquivoCallback = null;
            }
        }
    }

    private void enviarFoto(Uri uri) {
        if (!temCodigoTela()) { configurarTela(() -> enviarFoto(uri)); return; }
        estado.setText("Enviando foto…");
        new Thread(() -> {
            try {
                InputStream is = getContentResolver().openInputStream(uri);
                Bitmap bmp = BitmapFactory.decodeStream(is); is.close();
                int w = Math.min(900, bmp.getWidth());
                int h = Math.round((float) w * bmp.getHeight() / bmp.getWidth());
                Bitmap menor = Bitmap.createScaledBitmap(bmp, w, h, true);
                ByteArrayOutputStream saida = new ByteArrayOutputStream();
                menor.compress(Bitmap.CompressFormat.JPEG, 75, saida);
                boolean ok = new WsClient(prefs.getString("telaHost", Config.HOST_PADRAO), prefs.getString("telaCodigo", "")).enviar(saida.toByteArray());
                handler.post(() -> estado.setText(ok ? "✅ Foto enviada para a Lume 2.0" : "⚠️ Não consegui enviar. Confira a internet e tente de novo."));
            } catch (Exception e) {
                handler.post(() -> estado.setText("⚠️ Erro ao enviar a foto."));
            }
        }).start();
    }

    @Override public void onBackPressed() {
        if (web != null && web.getParent() != null && web.canGoBack()) web.goBack();
        else if (web != null && web.getParent() != null) { web = null; telaPrincipal(); }
        else super.onBackPressed();
    }
}
