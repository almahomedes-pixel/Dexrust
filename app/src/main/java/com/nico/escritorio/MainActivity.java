package com.nico.escritorio;

import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
  static { System.loadLibrary("escritorio"); }
  static native String filtrar(String nombres, String texto);

  final List<ResolveInfo> apps = new ArrayList<>(), visibles = new ArrayList<>();
  String nombres = "";
  LinearLayout cajon, fijadas;
  GridLayout escritorio;
  LinearLayout recientes;
  final LinkedHashMap<String, ResolveInfo> abiertas = new LinkedHashMap<>();
  ImageView fondo;
  BaseAdapter adaptador;
  SharedPreferences prefs;

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  GradientDrawable vidrio() {
    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        new int[]{0x66FFFFFF, 0x33FFFFFF});
    g.setCornerRadius(dp(20));
    g.setStroke(dp(1), 0x88FFFFFF);
    return g;
  }

  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getSharedPreferences("p", 0);
    Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    apps.addAll(getPackageManager().queryIntentActivities(i, 0));
    StringBuilder s = new StringBuilder();
    for (ResolveInfo r : apps) s.append(r.loadLabel(getPackageManager()).toString().replace('\n', ' ')).append('\n');
    nombres = s.toString().trim();

    FrameLayout raiz = new FrameLayout(this);
    raiz.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF0B1026, 0xFF274B7A}));

    fondo = new ImageView(this);
    fondo.setScaleType(ImageView.ScaleType.CENTER_CROP);
    raiz.addView(fondo, new FrameLayout.LayoutParams(-1, -1));
    ponerFondo();
    escritorio = new GridLayout(this);
    escritorio.setOrientation(GridLayout.VERTICAL);
    escritorio.setRowCount(3);
    raiz.addView(escritorio, new FrameLayout.LayoutParams(-2, -2));

    cajon = new LinearLayout(this);
    cajon.setOrientation(LinearLayout.VERTICAL);
    cajon.setBackground(vidrio());
    cajon.setPadding(dp(12), dp(8), dp(12), dp(8));
    cajon.setVisibility(View.GONE);
    EditText buscar = new EditText(this);
    buscar.setHint("Buscar");
    buscar.setSingleLine();
    buscar.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence c, int a, int d, int e) {}
      public void onTextChanged(CharSequence c, int a, int d, int e) { actualizar(c.toString()); }
      public void afterTextChanged(Editable e) {}
    });
    GridView grilla = new GridView(this);
    grilla.setNumColumns(prefs.getBoolean("chicos", false) ? 6 : 5);
    adaptador = new BaseAdapter() {
      public int getCount() { return visibles.size(); }
      public Object getItem(int p) { return visibles.get(p); }
      public long getItemId(int p) { return p; }
      public View getView(int p, View v, ViewGroup g) {
        ResolveInfo r = visibles.get(p);
        TextView t = new TextView(MainActivity.this);
        android.graphics.drawable.Drawable d = r.loadIcon(getPackageManager());
        d.setBounds(0, 0, dp(icono()), dp(icono()));
        t.setCompoundDrawables(null, d, null, null);
        t.setText(r.loadLabel(getPackageManager()));
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(1);
        t.setPadding(0, dp(8), 0, dp(8));
        return t;
      }
    };
    grilla.setAdapter(adaptador);
    grilla.setOnItemClickListener((a, v, p, id) -> abrir(visibles.get(p), false));
    grilla.setOnItemLongClickListener((a, v, p, id) -> { menu(v, visibles.get(p)); return true; });
    cajon.addView(buscar);
    cajon.addView(grilla);
    FrameLayout.LayoutParams lc = new FrameLayout.LayoutParams(dp(460), -1, Gravity.START);
    lc.setMargins(dp(8), dp(8), 0, dp(68));
    raiz.addView(cajon, lc);

    LinearLayout barra = new LinearLayout(this);
    barra.setGravity(Gravity.CENTER_VERTICAL);
    barra.setBackground(vidrio());
    barra.setPadding(dp(10), 0, dp(14), 0);
    Button inicio = new Button(this);
    inicio.setText("Apps");
    inicio.setOnClickListener(v -> cajon.setVisibility(cajon.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));
    barra.addView(inicio);
    Button ver = new Button(this);
    ver.setText("Escritorio");
    ver.setOnClickListener(v -> cajon.setVisibility(View.GONE));
    barra.addView(ver);
    recientes = new LinearLayout(this);
    barra.addView(recientes, new LinearLayout.LayoutParams(-2, -1));
    fijadas = new LinearLayout(this);
    fijadas.setGravity(Gravity.CENTER);
    barra.addView(fijadas, new LinearLayout.LayoutParams(0, -1, 1));
    TextView bateria = new TextView(this);
    bateria.setPadding(0, 0, dp(12), 0);
    int pct = getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
    bateria.setText(pct + " %");
    barra.addView(bateria);
    TextClock reloj = new TextClock(this);
    reloj.setFormat24Hour("HH:mm\ndd/MM");
    reloj.setFormat12Hour("h:mm a\ndd/MM");
    reloj.setGravity(Gravity.CENTER);
    barra.addView(reloj);
    Button volumen = new Button(this);
    volumen.setText("Vol");
    volumen.setOnClickListener(v -> getSystemService(android.media.AudioManager.class)
        .adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,
            android.media.AudioManager.ADJUST_SAME, android.media.AudioManager.FLAG_SHOW_UI));
    barra.addView(volumen);
    Button avisos = new Button(this);
    avisos.setText("Avisos");
    avisos.setOnClickListener(v -> verAvisos());
    barra.addView(avisos);
    Button ajustes = new Button(this);
    ajustes.setText("Ajustes");
    ajustes.setOnClickListener(this::panel);
    barra.addView(ajustes);
    Button salir = new Button(this);
    salir.setText("Salir");
    salir.setOnClickListener(v -> finishAndRemoveTask());
    barra.addView(salir);
    // Botones compactos: en el S9 horizontal deben caber también las apps fijadas
    for (int n = 0; n < barra.getChildCount(); n++)
      if (barra.getChildAt(n) instanceof Button) {
        Button x = (Button) barra.getChildAt(n);
        x.setMinWidth(0);
        x.setMinimumWidth(0);
        x.setTextSize(11);
        x.setPadding(dp(6), 0, dp(6), 0);
      }
    FrameLayout.LayoutParams lb = new FrameLayout.LayoutParams(-1, dp(56), Gravity.BOTTOM);
    lb.setMargins(dp(8), 0, dp(8), dp(6));
    raiz.addView(barra, lb);
    if (prefs.getBoolean("arriba", false)) {
      lb.gravity = Gravity.TOP;
      lb.setMargins(dp(8), dp(6), dp(8), 0);
      lc.setMargins(dp(8), dp(68), 0, dp(8));
      FrameLayout.LayoutParams le = (FrameLayout.LayoutParams) escritorio.getLayoutParams();
      le.topMargin = dp(68);
    }
    if (prefs.getBoolean("sinBateria", false)) bateria.setVisibility(View.GONE);
    if (prefs.getBoolean("sinReloj", false)) reloj.setVisibility(View.GONE);
    if (prefs.getBoolean("despierto", false))
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    setContentView(raiz);
    if (b == null) animar(raiz);
    actualizar("");
    dibujarFijadas();
    dibujarEscritorio();
  }

  void actualizar(String q) {
    visibles.clear();
    Set<String> ocultas = prefs.getStringSet("o", new HashSet<>());
    for (String n : filtrar(nombres, q).split(",")) {
      if (n.isEmpty()) continue;
      ResolveInfo r = apps.get(Integer.parseInt(n));
      if (!ocultas.contains(r.activityInfo.packageName)) visibles.add(r);
    }
    adaptador.notifyDataSetChanged();
  }

  void abrir(ResolveInfo r, boolean ventana) {
    Intent i = new Intent(Intent.ACTION_MAIN)
        .setClassName(r.activityInfo.packageName, r.activityInfo.name)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    ActivityOptions o = ActivityOptions.makeBasic();
    if (ventana) o.setLaunchBounds(new Rect(dp(80), dp(30), dp(520), dp(300)));
    try {
      startActivity(i, o.toBundle());
      recordar(r);
    } catch (Exception e) { Toast.makeText(this, "No se pudo abrir", Toast.LENGTH_SHORT).show(); }
    cajon.setVisibility(View.GONE);
  }

  void menu(View v, ResolveInfo r) {
    PopupMenu m = new PopupMenu(this, v);
    String p = r.activityInfo.packageName;
    Set<String> f = new HashSet<>(prefs.getStringSet("f", new HashSet<>()));
    m.getMenu().add(0, 1, 0, "Abrir en ventana");
    m.getMenu().add(0, 2, 0, f.contains(p) ? "Desfijar" : "Fijar en la barra");
    Set<String> e = new HashSet<>(prefs.getStringSet("e", new HashSet<>()));
    m.getMenu().add(0, 3, 0, e.contains(p) ? "Quitar del escritorio" : "Poner en el escritorio");
    m.getMenu().add(0, 4, 0, "Ocultar");
    m.getMenu().add(0, 7, 0, "Agregar a carpeta");
    m.getMenu().add(0, 5, 0, "Información de la app");
    m.getMenu().add(0, 6, 0, "Desinstalar");
    m.setOnMenuItemClickListener(x -> {
      if (x.getItemId() == 1) abrir(r, true);
      else if (x.getItemId() == 3) {
        if (!e.remove(p)) e.add(p);
        prefs.edit().putStringSet("e", e).apply();
        dibujarEscritorio();
      } else if (x.getItemId() == 4) {
        Set<String> o = new HashSet<>(prefs.getStringSet("o", new HashSet<>()));
        o.add(p);
        prefs.edit().putStringSet("o", o).apply();
        actualizar("");
      } else if (x.getItemId() == 7) {
        pedirCarpeta(Collections.singleton(p));
      } else if (x.getItemId() >= 5) {
        android.net.Uri u = android.net.Uri.fromParts("package", p, null);
        startActivity(new Intent(x.getItemId() == 5
            ? android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            : Intent.ACTION_DELETE, u));
      } else {
        if (!f.remove(p)) f.add(p);
        prefs.edit().putStringSet("f", f).apply();
        dibujarFijadas();
      }
      return true;
    });
    m.show();
  }

  void dibujarFijadas() {
    fijadas.removeAllViews();
    Set<String> f = prefs.getStringSet("f", new HashSet<>());
    for (ResolveInfo r : apps) {
      if (!f.contains(r.activityInfo.packageName)) continue;
      ImageView im = new ImageView(this);
      im.setImageDrawable(r.loadIcon(getPackageManager()));
      im.setPadding(dp(6), dp(8), dp(6), dp(8));
      im.setOnClickListener(v -> abrir(r, false));
      im.setOnLongClickListener(v -> { menu(v, r); return true; });
      fijadas.addView(im, new LinearLayout.LayoutParams(dp(52), -1));
    }
  }

  void dibujarEscritorio() {
    escritorio.removeAllViews();
    for (String nombre : prefs.getStringSet("carpetas", new HashSet<>())) {
      Button c = new Button(this);
      c.setText("▣ " + nombre);
      c.setOnClickListener(v -> abrirCarpeta(nombre));
      c.setOnLongClickListener(v -> {
        new AlertDialog.Builder(this).setTitle("¿Borrar la carpeta " + nombre + "?")
            .setPositiveButton("Borrar", (d, w) -> {
              Set<String> t = copia("carpetas");
              t.remove(nombre);
              prefs.edit().putStringSet("carpetas", t).remove("c_" + nombre).apply();
              dibujarEscritorio();
            }).setNegativeButton("Cancelar", null).show();
        return true;
      });
      escritorio.addView(c);
    }
    Set<String> e = prefs.getStringSet("e", new HashSet<>());
    for (ResolveInfo r : apps) {
      if (!e.contains(r.activityInfo.packageName)) continue;
      TextView t = new TextView(this);
      android.graphics.drawable.Drawable d = r.loadIcon(getPackageManager());
      d.setBounds(0, 0, dp(icono()), dp(icono()));
      t.setCompoundDrawables(null, d, null, null);
      t.setText(r.loadLabel(getPackageManager()));
      t.setTextColor(0xFFFFFFFF);
      t.setGravity(Gravity.CENTER);
      t.setMaxLines(1);
      t.setWidth(dp(84));
      t.setPadding(0, dp(12), 0, 0);
      t.setOnClickListener(v -> abrir(r, false));
      t.setOnLongClickListener(v -> { menu(v, r); return true; });
      escritorio.addView(t);
    }
  }

  void panel(View v) {
    String[][] op = {
        {"Wi-Fi", android.provider.Settings.ACTION_WIFI_SETTINGS},
        {"Bluetooth", android.provider.Settings.ACTION_BLUETOOTH_SETTINGS},
        {"Sonido", android.provider.Settings.ACTION_SOUND_SETTINGS},
        {"Pantalla", android.provider.Settings.ACTION_DISPLAY_SETTINGS}};
    PopupMenu m = new PopupMenu(this, v);
    for (int i = 0; i < op.length; i++) m.getMenu().add(0, i, i, op[i][0]);
    m.getMenu().add(0, 10, 10, "Cambiar fondo");
    m.getMenu().add(0, 11, 11, "Mostrar apps ocultas");
    m.getMenu().add(0, 12, 12, "Personalizar escritorio");
    m.getMenu().add(0, 13, 13, "Quitar fondo");
    m.getMenu().add(0, 14, 14, "Seleccionar varias apps");
    m.setOnMenuItemClickListener(x -> {
      int id = x.getItemId();
      if (id < op.length) startActivity(new Intent(op[id][1]));
      else if (id == 10)
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 1);
      else if (id == 14) seleccionar();
      else if (id == 12) personalizar();
      else if (id == 13) { prefs.edit().remove("fondo").apply(); recreate(); }
      else {
        prefs.edit().remove("o").apply();
        actualizar("");
      }
      return true;
    });
    m.show();
  }

  @Override protected void onActivityResult(int pedido, int res, Intent datos) {
    if (pedido != 1 || res != RESULT_OK || datos == null) return;
    getContentResolver().takePersistableUriPermission(datos.getData(), Intent.FLAG_GRANT_READ_URI_PERMISSION);
    prefs.edit().putString("fondo", datos.getData().toString()).apply();
    ponerFondo();
  }

  void ponerFondo() {
    String u = prefs.getString("fondo", null);
    if (u == null) return;
    try { fondo.setImageURI(android.net.Uri.parse(u)); }
    catch (Exception e) { prefs.edit().remove("fondo").apply(); }
  }

  /** Muestra las últimas 4 apps abiertas desde aquí (no las del sistema). */
  void recordar(ResolveInfo r) {
    String clave = r.activityInfo.packageName + "/" + r.activityInfo.name;
    abiertas.remove(clave);
    abiertas.put(clave, r);
    if (abiertas.size() > 4) abiertas.remove(abiertas.keySet().iterator().next());
    recientes.removeAllViews();
    for (Map.Entry<String, ResolveInfo> x : abiertas.entrySet()) {
      ResolveInfo a = x.getValue();
      ImageView im = new ImageView(this);
      im.setImageDrawable(a.loadIcon(getPackageManager()));
      im.setPadding(dp(5), dp(9), dp(5), dp(9));
      im.setBackgroundColor(0x22FFFFFF);
      im.setOnClickListener(v -> abrir(a, false));
      im.setOnLongClickListener(v -> { menu(v, a); return true; });
      recientes.addView(im, new LinearLayout.LayoutParams(dp(46), -1));
    }
  }

  @Override public void onBackPressed() {
    cajon.setVisibility(View.GONE);
  }

  int icono() { return prefs.getBoolean("chicos", false) ? 34 : 44; }

  void personalizar() {
    String[] claves = {"chicos", "arriba", "sinBateria", "sinReloj", "despierto"};
    String[] textos = {"Iconos pequeños", "Barra arriba", "Ocultar batería",
        "Ocultar reloj", "Mantener pantalla encendida"};
    boolean[] v = new boolean[claves.length];
    for (int n = 0; n < v.length; n++) v[n] = prefs.getBoolean(claves[n], false);
    new AlertDialog.Builder(this)
        .setTitle("Personalizar")
        .setMultiChoiceItems(textos, v, (d, n, si) -> v[n] = si)
        .setPositiveButton("Aplicar", (d, w) -> {
          SharedPreferences.Editor e = prefs.edit();
          for (int n = 0; n < v.length; n++) e.putBoolean(claves[n], v[n]);
          e.apply();
          recreate();
        })
        .setNegativeButton("Cancelar", null)
        .show();
  }

  Set<String> copia(String clave) {
    return new HashSet<>(prefs.getStringSet(clave, new HashSet<>()));
  }

  void sumar(String clave, Collection<String> paquetes) {
    Set<String> t = copia(clave);
    t.addAll(paquetes);
    prefs.edit().putStringSet(clave, t).apply();
  }

  void pedirCarpeta(Collection<String> paquetes) {
    EditText nombre = new EditText(this);
    nombre.setSingleLine();
    new AlertDialog.Builder(this).setTitle("Nombre de la carpeta").setView(nombre)
        .setPositiveButton("Guardar", (d, w) -> {
          String n = nombre.getText().toString().trim();
          if (n.isEmpty()) return;
          sumar("carpetas", Collections.singleton(n));
          sumar("c_" + n, paquetes);
          dibujarEscritorio();
        }).setNegativeButton("Cancelar", null).show();
  }

  void abrirCarpeta(String nombre) {
    Set<String> dentro = copia("c_" + nombre);
    List<ResolveInfo> lista = new ArrayList<>();
    List<String> textos = new ArrayList<>();
    for (ResolveInfo r : apps)
      if (dentro.contains(r.activityInfo.packageName)) {
        lista.add(r);
        textos.add(r.loadLabel(getPackageManager()).toString());
      }
    new AlertDialog.Builder(this).setTitle(nombre)
        .setItems(textos.toArray(new String[0]), (d, n) -> abrir(lista.get(n), false))
        .show();
  }

  void seleccionar() {
    String[] textos = new String[apps.size()];
    boolean[] marcadas = new boolean[apps.size()];
    for (int n = 0; n < textos.length; n++)
      textos[n] = apps.get(n).loadLabel(getPackageManager()).toString();
    new AlertDialog.Builder(this).setTitle("Seleccionar apps")
        .setMultiChoiceItems(textos, marcadas, (d, n, si) -> marcadas[n] = si)
        .setPositiveButton("Continuar", (d, w) -> {
          List<String> p = new ArrayList<>();
          for (int n = 0; n < marcadas.length; n++)
            if (marcadas[n]) p.add(apps.get(n).activityInfo.packageName);
          if (p.isEmpty()) return;
          String[] acciones = {"Fijar en la barra", "Poner en el escritorio", "Ocultar", "Crear carpeta"};
          new AlertDialog.Builder(this).setItems(acciones, (d2, a) -> {
            if (a == 3) { pedirCarpeta(p); return; }
            sumar(new String[]{"f", "e", "o"}[a], p);
            dibujarFijadas();
            dibujarEscritorio();
            actualizar("");
          }).show();
        }).setNegativeButton("Cancelar", null).show();
  }

  /** Las letras aparecen de una en una sobre fondo negro. */
  void animar(FrameLayout raiz) {
    TextView t = new TextView(this);
    t.setBackgroundColor(0xFF000000);
    t.setTextColor(0xFFFFFFFF);
    t.setTextSize(44);
    t.setGravity(Gravity.CENTER);
    t.setClickable(true);
    raiz.addView(t, new FrameLayout.LayoutParams(-1, -1));
    String palabra = "Escritorio";
    for (int n = 1; n <= palabra.length(); n++) {
      String parte = palabra.substring(0, n);
      t.postDelayed(() -> t.setText(parte), n * 220L);
    }
    t.postDelayed(() -> t.animate().alpha(0).setDuration(500)
        .withEndAction(() -> raiz.removeView(t)), palabra.length() * 220L + 800);
  }

  void verAvisos() {
    if (Avisos.activo == null) {
      startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
      return;
    }
    List<String> textos = new ArrayList<>();
    List<PendingIntent> acciones = new ArrayList<>();
    for (android.service.notification.StatusBarNotification n : Avisos.activo.getActiveNotifications()) {
      Bundle x = n.getNotification().extras;
      CharSequence titulo = x.getCharSequence(Notification.EXTRA_TITLE);
      if (titulo == null) continue;
      CharSequence texto = x.getCharSequence(Notification.EXTRA_TEXT);
      textos.add(titulo + (texto == null ? "" : "\n" + texto));
      acciones.add(n.getNotification().contentIntent);
    }
    AlertDialog.Builder d = new AlertDialog.Builder(this).setTitle("Notificaciones");
    if (textos.isEmpty()) d.setMessage("No hay notificaciones");
    else d.setItems(textos.toArray(new String[0]), (v, n) -> {
      try { if (acciones.get(n) != null) acciones.get(n).send(); }
      catch (PendingIntent.CanceledException e) {
        Toast.makeText(this, "Ya no está disponible", Toast.LENGTH_SHORT).show();
      }
    });
    d.show();
  }
}
