package br.com.bentech.centralmultimidia;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.content.Intent;
import android.net.Uri;
import java.io.File;
import java.util.Arrays;
import java.util.Comparator;

public class FilesActivity extends Activity {
    LinearLayout root, list;
    TextView pathView, status;
    File current;
    final int BG = Color.rgb(13,18,25), PANEL = Color.rgb(25,34,45);
    final int CYAN = Color.rgb(0,210,220), WHITE = Color.WHITE;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        buildUI();
        File ext = Environment.getExternalStorageDirectory();
        current = ext;
        showFiles();
    }

    void buildUI() {
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18,12,18,12); root.setBackgroundColor(BG);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("◆ CENTRAL MULTIMÍDIA", 23, CYAN);
        brand.setTypeface(null, Typeface.BOLD);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView offline = text("● OFFLINE", 14, Color.rgb(90,220,140));
        header.addView(offline);
        root.addView(header);

        TextView subtitle = text("GERENCIADOR DE ARQUIVOS", 12, Color.LTGRAY);
        subtitle.setPadding(2,4,2,12); root.addView(subtitle);

        LinearLayout actions = new LinearLayout(this);
        addAction(actions, "INÍCIO", new Runnable(){public void run(){
            current = Environment.getExternalStorageDirectory(); showFiles();
        }});
        addAction(actions, "VOLTAR", new Runnable(){public void run(){
            if(current.getParentFile()!=null){ current=current.getParentFile(); showFiles(); }
        }});
        addAction(actions, "ATUALIZAR", new Runnable(){public void run(){showFiles();}});
        addAction(actions, "PAINEL", new Runnable(){public void run(){finish();}});
        root.addView(actions);

        pathView = text("", 13, CYAN); pathView.setPadding(4,12,4,8); root.addView(pathView);
        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        status = text("Pronto", 12, Color.LTGRAY);
        status.setPadding(4,8,4,2); root.addView(status);
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size);
        t.setTextColor(color); return t;
    }

    void addAction(LinearLayout row, String label, final Runnable r) {
        Button b = new Button(this); b.setText(label); b.setTextSize(11);
        b.setTextColor(WHITE); b.setBackgroundColor(PANEL);
        b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){r.run();}});
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,54,1);
        p.setMargins(3,2,3,2); row.addView(b,p);
    }

    void showFiles() {
        list.removeAllViews();
        pathView.setText(current.getAbsolutePath());
        File[] files = current.listFiles();
        if(files == null) { status.setText("Não foi possível acessar esta pasta."); return; }
        Arrays.sort(files, new Comparator<File>() {
            public int compare(File a, File b) {
                if(a.isDirectory()!=b.isDirectory()) return a.isDirectory()?-1:1;
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        for(final File f: files) {
            if(f.isHidden()) continue;
            LinearLayout item = new LinearLayout(this);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(12,8,12,8);
            item.setBackgroundColor(PANEL);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1,-2);
            ip.setMargins(0,2,0,2); list.addView(item,ip);

            String icon = f.isDirectory() ? "📁" : iconFor(f);
            TextView name = text(icon+"  "+f.getName(), 16, WHITE);
            item.addView(name,new LinearLayout.LayoutParams(0,48,1));
            TextView meta = text(f.isDirectory()?"PASTA":size(f.length()),11,Color.LTGRAY);
            item.addView(meta);
            item.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
                if(f.isDirectory()){current=f;showFiles();} else openFile(f);
            }});
            item.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){
                String[] opts = {"Abrir","Informações"};
                new AlertDialog.Builder(FilesActivity.this).setTitle(f.getName())
                    .setItems(opts,new DialogInterface.OnClickListener(){
                        public void onClick(DialogInterface d,int w){
                            if(w==0) openFile(f);
                            else new AlertDialog.Builder(FilesActivity.this)
                                .setMessage("Caminho: "+f.getAbsolutePath()+"\nTamanho: "+size(f.length()))
                                .setPositiveButton("OK",null).show();
                        }}).show();
                return true;
            }});
        }
        status.setText(files.length+" itens • Toque para abrir • Segure para opções");
    }

    String iconFor(File f) {
        String n=f.getName().toLowerCase();
        if(n.matches(".*\\.(mp3|wav|ogg|m4a|flac|aac)$")) return "♫";
        if(n.matches(".*\\.(mp4|mkv|avi|3gp|mov|webm)$")) return "▶";
        if(n.matches(".*\\.(jpg|jpeg|png|gif|bmp|webp)$")) return "▧";
        if(n.matches(".*\\.(pdf|txt|doc|docx)$")) return "▤";
        return "◈";
    }
    String size(long n) {
        if(n<1024)return n+" B";
        if(n<1048576)return (n/1024)+" KB";
        return String.format("%.1f MB",n/1048576.0);
    }
    void openFile(File f) {
        String n=f.getName().toLowerCase(), mime="*/*";
        if(n.matches(".*\\.(mp3|wav|ogg|m4a|flac|aac)$")) mime="audio/*";
        else if(n.matches(".*\\.(mp4|mkv|avi|3gp|mov|webm)$")) mime="video/*";
        else if(n.matches(".*\\.(jpg|jpeg|png|gif|bmp|webp)$")) mime="image/*";
        try {
            Intent i=new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(Uri.fromFile(f),mime);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch(Exception e) {
            Toast.makeText(this,"Nenhum aplicativo compatível encontrado.",Toast.LENGTH_SHORT).show();
        }
    }
    @Override public void onBackPressed() {
        if(current!=null && current.getParentFile()!=null){current=current.getParentFile();showFiles();}
        else super.onBackPressed();
    }
}
