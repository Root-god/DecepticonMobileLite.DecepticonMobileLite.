package com.decepticon.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.os.Environment;
import android.net.wifi.WifiManager;
import android.content.Intent;
import android.net.Uri;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.net.InetAddress;
import java.net.Socket;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Date;
import java.text.SimpleDateFormat;
import com.jcraft.jsch.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final int BG = Color.rgb(9,9,11), PANEL = Color.rgb(23,23,27), RED = Color.rgb(241,43,61), WHITE = Color.rgb(242,242,245), MUTED = Color.rgb(160,160,170);
    private EditText endpoint, model, prompt;
    private TextView chat, status;
    private ScrollView scroll;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private static final int PICK_APK = 701;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(16),dp(14),dp(16),dp(12)); root.setBackgroundColor(BG);
        TextView brand = new TextView(this); brand.setText("DECEPTICON"); brand.setTextColor(RED); brand.setTextSize(27); brand.setTypeface(Typeface.DEFAULT,Typeface.BOLD); brand.setLetterSpacing(.12f); root.addView(brand);
        TextView sub = new TextView(this); sub.setText("MOBILE LITE  //  LOCAL AI CONSOLE"); sub.setTextColor(MUTED); sub.setTextSize(10); sub.setLetterSpacing(.12f); root.addView(sub);
        status = new TextView(this); status.setText("● НЕ ПОДКЛЮЧЕНО  ·  Ollama"); status.setTextColor(MUTED); status.setTextSize(12); status.setPadding(0,dp(12),0,dp(8)); root.addView(status);
        endpoint = field("Адрес Ollama, например http://192.168.1.10:11434"); endpoint.setText(getPreferences(0).getString("endpoint","http://192.168.1.10:11434")); root.addView(endpoint,lp());
        model = field("Модель, например qwen2.5:1.5b"); model.setText(getPreferences(0).getString("model","qwen2.5:1.5b")); root.addView(model,lp());
        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        Button test = button("ПРОВЕРИТЬ"); Button models = button("МОДЕЛИ"); actions.addView(test,new LinearLayout.LayoutParams(0,dp(46),1)); actions.addView(models,new LinearLayout.LayoutParams(0,dp(46),1)); root.addView(actions);
        test.setOnClickListener(v -> { save(); request("/api/tags", null, true); });
        models.setOnClickListener(v -> { save(); request("/api/tags", null, false); });
        TextView label = new TextView(this); label.setText("AI CHAT"); label.setTextColor(RED); label.setTypeface(null,Typeface.BOLD); label.setPadding(0,dp(14),0,dp(6)); root.addView(label);
        scroll = new ScrollView(this); scroll.setFillViewport(true); chat = new TextView(this); chat.setTextColor(WHITE); chat.setTextSize(14); chat.setPadding(dp(12),dp(12),dp(12),dp(12)); chat.setText("DECEPTICON READY\nУкажи адрес компьютера с Ollama и нажми ПРОВЕРИТЬ.\n\nВажно: телефон и компьютер должны быть в одной сети Wi-Fi. На компьютере Ollama должна принимать подключения из локальной сети."); chat.setBackgroundColor(PANEL); scroll.addView(chat); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        TextView toolsTitle = new TextView(this); toolsTitle.setText("ИНСТРУМЕНТЫ БЕЗ ROOT"); toolsTitle.setTextColor(RED); toolsTitle.setTypeface(null,Typeface.BOLD); toolsTitle.setPadding(0,dp(12),0,dp(6)); root.addView(toolsTitle);
        LinearLayout tools1 = new LinearLayout(this); tools1.setOrientation(LinearLayout.HORIZONTAL);
        Button apk = button("АНАЛИЗ APK"); Button wifi = button("СКАНЕР WI-FI"); tools1.addView(apk,new LinearLayout.LayoutParams(0,dp(44),1)); tools1.addView(wifi,new LinearLayout.LayoutParams(0,dp(44),1)); root.addView(tools1);
        LinearLayout tools2 = new LinearLayout(this); tools2.setOrientation(LinearLayout.HORIZONTAL);
        Button diag = button("ДИАГНОСТИКА"); Button hist = button("ИСТОРИЯ"); tools2.addView(diag,new LinearLayout.LayoutParams(0,dp(44),1)); tools2.addView(hist,new LinearLayout.LayoutParams(0,dp(44),1)); root.addView(tools2);
        Button kali = button("ПАНЕЛЬ KALI LINUX (SSH)"); root.addView(kali,new LinearLayout.LayoutParams(-1,dp(44)));
        apk.setOnClickListener(v -> pickApk()); wifi.setOnClickListener(v -> scanWifi()); diag.setOnClickListener(v -> diagnostics()); hist.setOnClickListener(v -> showHistory()); kali.setOnClickListener(v -> kaliDialog());
        prompt = field("Напиши запрос ИИ..."); root.addView(prompt,lp()); Button send = button("ОТПРАВИТЬ ЗАПРОС"); root.addView(send,new LinearLayout.LayoutParams(-1,dp(48))); send.setOnClickListener(v -> sendMessage());
        setContentView(root);
    }
    private EditText field(String hint) { EditText e=new EditText(this); e.setSingleLine(true); e.setTextColor(WHITE); e.setHintTextColor(MUTED); e.setHint(hint); e.setTextSize(13); e.setPadding(dp(12),0,dp(12),0); e.setBackgroundColor(PANEL); return e; }
    private LinearLayout.LayoutParams lp(){ LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48)); p.bottomMargin=dp(8); return p; }
    private Button button(String text){ Button b=new Button(this); b.setText(text); b.setTextColor(WHITE); b.setTextSize(12); b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(RED)); return b; }
    private int dp(int n){ return (int)(n*getResources().getDisplayMetrics().density+.5f); }
    private void save(){ getPreferences(0).edit().putString("endpoint",endpoint.getText().toString().trim()).putString("model",model.getText().toString().trim()).apply(); }
    private String base(){ String s=endpoint.getText().toString().trim(); while(s.endsWith("/"))s=s.substring(0,s.length()-1); return s; }
    private String get(String path) throws Exception { HttpURLConnection c=(HttpURLConnection)new URL(base()+path).openConnection(); c.setConnectTimeout(5000); c.setReadTimeout(8000); c.setRequestMethod("GET"); int code=c.getResponseCode(); InputStream in=code<400?c.getInputStream():c.getErrorStream(); String out=read(in); c.disconnect(); if(code>=400)throw new Exception("HTTP "+code+": "+out); return out; }
    private String read(InputStream in)throws Exception{ ByteArrayOutputStream b=new ByteArrayOutputStream(); byte[] buf=new byte[2048]; int n; while((n=in.read(buf))!=-1)b.write(buf,0,n); return b.toString("UTF-8"); }
    private void request(String path, JSONObject body, boolean test){ status.setText("● ПОДКЛЮЧЕНИЕ..."); worker.execute(() -> { try { String result; if(body==null) result=get(path); else { HttpURLConnection c=(HttpURLConnection)new URL(base()+path).openConnection(); c.setConnectTimeout(8000); c.setReadTimeout(120000); c.setRequestMethod("POST"); c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json; charset=utf-8"); try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes(StandardCharsets.UTF_8));} int code=c.getResponseCode(); result=read(code<400?c.getInputStream():c.getErrorStream()); c.disconnect(); if(code>=400)throw new Exception("HTTP "+code+": "+result); }
            final String r=result; runOnUiThread(() -> { status.setText("● OLLAMA ДОСТУПНА"); if(path.equals("/api/tags")){ try{JSONArray a=new JSONObject(r).optJSONArray("models"); StringBuilder s=new StringBuilder(test?"СОЕДИНЕНИЕ УСПЕШНО\n\n":"ДОСТУПНЫЕ МОДЕЛИ\n\n"); if(a!=null)for(int i=0;i<a.length();i++)s.append("• ").append(a.getJSONObject(i).optString("name")).append("\n"); chat.setText(s.toString());}catch(Exception e){chat.setText(r);} } else append("ИИ: "+extract(r)); });
        }catch(Exception e){runOnUiThread(() -> {status.setText("● ОШИБКА ПОДКЛЮЧЕНИЯ"); append("Ошибка: "+e.getMessage()+"\nПроверь IP, Wi-Fi и настройки Ollama.");});}}); }
    private void saveHistory(String line){
        String old=getPreferences(0).getString("history","");
        String stamp=new SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(new Date());
        String all=(stamp+"  "+line+"\n"+old); if(all.length()>12000)all=all.substring(0,12000);
        getPreferences(0).edit().putString("history",all).apply();
    }
    private void showHistory(){String h=getPreferences(0).getString("history","История пока пуста."); new android.app.AlertDialog.Builder(this).setTitle("ИСТОРИЯ ДЕЙСТВИЙ").setMessage(h).setPositiveButton("ОЧИСТИТЬ",(d,w)->getPreferences(0).edit().remove("history").apply()).setNegativeButton("ЗАКРЫТЬ",null).show();}
    private void diagnostics(){
        android.app.ActivityManager am=(android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE); android.app.ActivityManager.MemoryInfo mi=new android.app.ActivityManager.MemoryInfo(); am.getMemoryInfo(mi);
        android.os.StatFs fs=new android.os.StatFs(Environment.getDataDirectory().getPath()); long free=fs.getAvailableBytes()/1048576L;
        android.content.Intent battery=registerReceiver(null,new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)); int level=battery==null?-1:battery.getIntExtra("level",-1);
        WifiManager wm=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE); int ip=wm==null||wm.getConnectionInfo()==null?0:wm.getConnectionInfo().getIpAddress();
        String ipText=String.format(Locale.US,"%d.%d.%d.%d",ip&255,(ip>>8)&255,(ip>>16)&255,(ip>>24)&255);
        String report="ANDROID DIAGNOSTICS\nМодель: "+Build.MANUFACTURER+" "+Build.MODEL+"\nAndroid: "+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")\nСвободная RAM: "+(mi.availMem/1048576L)+" МБ / "+(mi.totalMem/1048576L)+" МБ\nСвободное хранилище: "+free+" МБ\nБатарея: "+level+"%\nWi-Fi IP: "+ipText+"\nRoot: приложение не запрашивает.";
        append(report); saveHistory("Диагностика устройства");
    }
    private void pickApk(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i,PICK_APK);}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data); if(requestCode==PICK_APK&&resultCode==RESULT_OK&&data!=null){Uri uri=data.getData(); worker.execute(()->analyzeApk(uri));}}
    private void analyzeApk(Uri uri){try{
        File f=File.createTempFile("inspect-", ".apk",getCacheDir()); MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(InputStream in=getContentResolver().openInputStream(uri); FileOutputStream out=new FileOutputStream(f)){byte[] b=new byte[8192];int n;while((n=in.read(b))>0){md.update(b,0,n);out.write(b,0,n);}}
        StringBuilder hash=new StringBuilder();for(byte x:md.digest())hash.append(String.format(Locale.US,"%02x",x));
        PackageInfo pi=getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(),PackageManager.GET_PERMISSIONS);
        StringBuilder r=new StringBuilder("APK ANALYSIS\nSHA-256: ").append(hash).append("\nРазмер: ").append(f.length()/1024).append(" КБ\n");
        if(pi!=null){r.append("Пакет: ").append(pi.packageName).append("\nВерсия: ").append(pi.versionName).append("\nTarget SDK: ").append(pi.applicationInfo.targetSdkVersion).append("\nРазрешения:\n"); if(pi.requestedPermissions!=null)for(String perm:pi.requestedPermissions)r.append("• ").append(perm).append("\n");}
        else r.append("Не удалось прочитать манифест APK.\n");
        r.append("\nЭто статическая проверка метаданных и хеша, не антивирусный вердикт. Не устанавливай неизвестные APK."); final String out=r.toString();runOnUiThread(()->append(out));saveHistory("Анализ APK: "+f.getName()); f.delete();
    }catch(Exception e){runOnUiThread(()->append("Ошибка анализа APK: "+e.getMessage()));}}
    private void scanWifi(){
        WifiManager wm=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE); int ip=wm==null||wm.getConnectionInfo()==null?0:wm.getConnectionInfo().getIpAddress();
        if(ip==0){append("Нет IP-адреса Wi-Fi. Подключись к своей сети Wi-Fi.");return;}
        String prefix=String.format(Locale.US,"%d.%d.%d.",ip&255,(ip>>8)&255,(ip>>16)&255); append("Сканирование локальной сети "+prefix+"0/24. Проверяются только распространённые открытые TCP-порты; сканируй только свою сеть.");
        worker.execute(()->{StringBuilder found=new StringBuilder("РЕЗУЛЬТАТ СКАНИРОВАНИЯ\n");int count=0;int[] ports={22,80,443,8080};
            for(int host=1;host<255;host++){String addr=prefix+host;if(addr.equals(String.format(Locale.US,"%d.%d.%d.%d",ip&255,(ip>>8)&255,(ip>>16)&255,(ip>>24)&255)))continue;
                for(int port:ports){try(Socket socket=new Socket()){socket.connect(new java.net.InetSocketAddress(addr,port),70);found.append(addr).append(":").append(port).append(" открыт\n");count++;}catch(Exception ignored){}}
            }
            if(count==0)found.append("Открытые проверяемые порты не обнаружены.");final String result=found.toString();runOnUiThread(()->append(result));saveHistory("Сканирование локальной Wi-Fi сети");
        });
    }
    private void kaliDialog(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(8),dp(16),0);
        EditText host=field("IP Kali Linux");EditText user=field("Пользователь SSH");EditText pass=field("Пароль SSH");pass.setInputType(129);EditText cmd=field("Команда (например: uname -a)");box.addView(host,lp());box.addView(user,lp());box.addView(pass,lp());box.addView(cmd,lp());
        new android.app.AlertDialog.Builder(this).setTitle("ПОДКЛЮЧЕНИЕ К KALI ПО SSH").setView(box).setPositiveButton("ВЫПОЛНИТЬ",(d,w)->{String h=host.getText().toString().trim(),u=user.getText().toString().trim(),p=pass.getText().toString(),c=cmd.getText().toString().trim();if(h.isEmpty()||u.isEmpty()||c.isEmpty()){append("Заполни IP, пользователя и команду.");return;}if(!(c.equals("uname -a")||c.equals("uptime")||c.equals("whoami")||c.equals("df -h")||c.equals("free -h")||c.equals("docker ps")||c.equals("ip addr"))){append("Команда не разрешена в мобильной панели. Доступны: uname -a, uptime, whoami, df -h, free -h, docker ps, ip addr.");return;}worker.execute(()->runSsh(h,u,p,c));}).setNegativeButton("ОТМЕНА",null).show();
    }
    private void runSsh(String host,String user,String password,String command){Session session=null;try{JSch j=new JSch();session=j.getSession(user,host,22);session.setPassword(password);java.util.Properties cfg=new java.util.Properties();cfg.put("StrictHostKeyChecking","no");session.setConfig(cfg);session.connect(8000);ChannelExec ch=(ChannelExec)session.openChannel("exec");ch.setCommand(command);ch.setInputStream(null);ByteArrayOutputStream out=new ByteArrayOutputStream();ch.setOutputStream(out);ch.connect(5000);long end=System.currentTimeMillis()+10000;while(!ch.isClosed()&&System.currentTimeMillis()<end)Thread.sleep(100);ch.disconnect();String result="KALI: "+command+"\n"+out.toString("UTF-8");runOnUiThread(()->append(result));saveHistory("SSH Kali: "+command);}catch(Exception e){runOnUiThread(()->append("SSH ошибка: "+e.getMessage()));}finally{if(session!=null)session.disconnect();}}
    private String extract(String json){try{return new JSONObject(json).getJSONObject("message").optString("content");}catch(Exception e){return json;}}
    private void append(String s){ chat.append("\n\n"+s); scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN)); }
    private void sendMessage(){ String q=prompt.getText().toString().trim(); if(q.isEmpty())return; save(); append("ВЫ: "+q); saveHistory("Запрос ИИ: "+q); prompt.setText(""); ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(prompt.getWindowToken(),0); try{JSONObject msg=new JSONObject(); msg.put("role","user"); msg.put("content",q); JSONArray arr=new JSONArray(); arr.put(msg); JSONObject body=new JSONObject(); body.put("model",model.getText().toString().trim()); body.put("messages",arr); body.put("stream",false); request("/api/chat",body,false);}catch(Exception e){append("Ошибка подготовки запроса: "+e.getMessage());} }
    @Override protected void onDestroy(){super.onDestroy();worker.shutdownNow();}
}
