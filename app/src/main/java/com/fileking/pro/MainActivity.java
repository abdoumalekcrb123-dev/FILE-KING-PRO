package com.fileking.pro;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import androidx.documentfile.provider.DocumentFile;
import java.io.*;
import java.util.*;
import java.util.zip.*;

public class MainActivity extends Activity {

    static final int TREE = 10, ZIP = 11;
    LinearLayout root, list;
    TextView path;
    DocumentFile home, here;

    int bg = Color.rgb(9,13,24);
    int card = Color.rgb(20,30,50);
    int cyan = Color.rgb(57,213,255);

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        ui();

        String saved = getPreferences(0).getString("tree", null);
        if (saved == null) {
            pickTree();
        } else {
            Uri u = Uri.parse(saved);
            home = DocumentFile.fromTreeUri(this, u);
            here = home;
            showFiles();
        }
    }

    void ui() {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(bg);
        setContentView(root);

        LinearLayout top = new LinearLayout(this);
        top.setPadding(16,18,16,12);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("👑 FILE KING PRO");
        title.setTextColor(-1);
        title.setTextSize(21);
        title.setTypeface(null,1);
        top.addView(title, new LinearLayout.LayoutParams(0,-2,1));

        Button choose = btn("المجلد");
        choose.setOnClickListener(v -> pickTree());
        top.addView(choose);
        root.addView(top);

        path = new TextView(this);
        path.setTextColor(cyan);
        path.setPadding(18,8,18,12);
        root.addView(path);

        LinearLayout acts = new LinearLayout(this);
        acts.setPadding(8,4,8,12);

        action(acts,"＋ مجلد",v -> folder());
        action(acts,"ضغط ZIP",v -> zip());
        action(acts,"فك ZIP",v -> pickZip());
        root.addView(acts);

        ScrollView sc = new ScrollView(this);
        list = new LinearLayout(this);
        list.setPadding(10,4,10,20);
        list.setOrientation(1);
        sc.addView(list);
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));

        TextView foot = new TextView(this);
        foot.setText("مدير الملفات والأرشيفات");
        foot.setTextColor(Color.GRAY);
        foot.setGravity(17);
        foot.setPadding(8,12,8,14);
        root.addView(foot);
    }

    Button btn(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTextColor(-1);
        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(card)
        );
        return b;
    }

    void action(LinearLayout row,String s,View.OnClickListener l) {
        Button b = btn(s);
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(0,50,1);
        p.setMargins(3,0,3,0);
        row.addView(b,p);
        b.setOnClickListener(l);
    }

    void pickTree() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION |
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION |
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        );
        startActivityForResult(i,TREE);
    }

    @Override
    protected void onActivityResult(int r,int c,Intent d) {
        super.onActivityResult(r,c,d);

        if(c != RESULT_OK || d == null) return;

        if(r == TREE) {
            Uri u = d.getData();

            try {
                getContentResolver().takePersistableUriPermission(
                    u,d.getFlags() & 3
                );
            } catch(Exception e) {}

            getPreferences(0).edit()
                .putString("tree",u.toString()).apply();

            home = DocumentFile.fromTreeUri(this,u);
            here = home;
            showFiles();
        }

        if(r == ZIP) unzip(d.getData());
    }

    void showFiles() {
        if(here == null) return;

        path.setText("📁 " +
            (here == home ? "التخزين الداخلي" : here.getName()));

        list.removeAllViews();

        DocumentFile[] a = here.listFiles();

        Arrays.sort(a,(x,y) ->
            x.isDirectory() != y.isDirectory()
            ? (x.isDirectory() ? -1 : 1)
            : x.getName().compareToIgnoreCase(y.getName())
        );

        if(a.length == 0) {
            TextView t = new TextView(this);
            t.setText("المجلد فارغ");
            t.setTextColor(Color.GRAY);
            t.setGravity(17);
            t.setPadding(10,50,10,50);
            list.addView(t);
        }

        for(DocumentFile f : a) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(12,13,10,13);
            row.setBackgroundColor(card);

            LinearLayout.LayoutParams rp =
                new LinearLayout.LayoutParams(-1,-2);
            rp.setMargins(0,0,0,6);
            list.addView(row,rp);

            TextView ico = new TextView(this);
            ico.setText(f.isDirectory() ? "📁" : "📄");
            ico.setTextSize(23);
            row.addView(ico);

            TextView name = new TextView(this);
            name.setText("  " + f.getName() +
                (f.isDirectory() ? "/" : ""));
            name.setTextColor(-1);
            name.setTextSize(15);
            row.addView(name,new LinearLayout.LayoutParams(0,-2,1));

            TextView more = new TextView(this);
            more.setText("⋮");
            more.setTextColor(cyan);
            more.setTextSize(24);
            row.addView(more);

            row.setOnClickListener(v -> {
                if(f.isDirectory()) {
                    here = f;
                    showFiles();
                } else {
                    options(f);
                }
            });

            more.setOnClickListener(v -> options(f));
        }
    }

    void options(DocumentFile f) {
        String[] o = {"فتح","إعادة تسمية","حذف","معلومات"};

        new AlertDialog.Builder(this)
            .setTitle(f.getName())
            .setItems(o,(d,n) -> {
                if(n == 0) {
                    if(f.isDirectory()) {
                        here = f;
                        showFiles();
                    } else openFile(f);
                }

                if(n == 1) rename(f);

                if(n == 2) {
                    new AlertDialog.Builder(this)
                        .setMessage("حذف الملف؟")
                        .setPositiveButton("حذف",(x,y) -> {
                            f.delete();
                            showFiles();
                        })
                        .setNegativeButton("إلغاء",null)
                        .show();
                }

                if(n == 3)
                    msg("الحجم: " + f.length() + " bytes");
            })
            .show();
    }

    void openFile(DocumentFile f) {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(f.getUri(),"*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            startActivity(i);
        } catch(Exception e) {
            msg("لا يوجد تطبيق لفتح هذا الملف");
        }
    }

    void rename(DocumentFile f) {
        EditText e = new EditText(this);
        e.setText(f.getName());

        new AlertDialog.Builder(this)
            .setTitle("إعادة تسمية")
            .setView(e)
            .setPositiveButton("حفظ",(d,w) -> {
                String s = e.getText().toString().trim();
                if(!s.isEmpty()) f.renameTo(s);
                showFiles();
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    void folder() {
        EditText e = new EditText(this);
        e.setHint("اسم المجلد");

        new AlertDialog.Builder(this)
            .setTitle("مجلد جديد")
            .setView(e)
            .setPositiveButton("إنشاء",(d,w) -> {
                String s = e.getText().toString().trim();
                if(!s.isEmpty()) here.createDirectory(s);
                showFiles();
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    void zip() {
        DocumentFile[] fs = here.listFiles();

        if(fs.length == 0) {
            msg("المجلد فارغ");
            return;
        }

        EditText e = new EditText(this);
        e.setText("Archive.zip");

        new AlertDialog.Builder(this)
            .setTitle("إنشاء أرشيف")
            .setView(e)
            .setPositiveButton("ضغط",(d,w) -> {
                String n = e.getText().toString();
                if(!n.endsWith(".zip")) n += ".zip";
                new Thread(() -> makeZip(fs,n)).start();
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    void makeZip(DocumentFile[] fs,String n) {
        try {
            DocumentFile out =
                here.createFile("application/zip",n);

            ZipOutputStream z = new ZipOutputStream(
                getContentResolver().openOutputStream(out.getUri())
            );

            byte[] b = new byte[8192];

            for(DocumentFile f : fs)
                addZip(f,f.getName(),z,b);

            z.close();

            runOnUiThread(() -> {
                msg("تم إنشاء " + n);
                showFiles();
            });

        } catch(Exception e) {
            runOnUiThread(() -> msg("تعذر إنشاء ZIP"));
        }
    }

    void addZip(DocumentFile f,String p,
                ZipOutputStream z,byte[] b) throws Exception {

        if(f.isDirectory()) {
            DocumentFile[] kids = f.listFiles();

            if(kids.length == 0) {
                z.putNextEntry(new ZipEntry(p + "/"));
                z.closeEntry();
            }

            for(DocumentFile k : kids)
                addZip(k,p + "/" + k.getName(),z,b);

        } else {
            z.putNextEntry(new ZipEntry(p));

            InputStream in =
                getContentResolver().openInputStream(f.getUri());

            int n;
            while((n = in.read(b)) > 0) z.write(b,0,n);

            in.close();
            z.closeEntry();
        }
    }

    void pickZip() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/zip");
        startActivityForResult(i,ZIP);
    }

    void unzip(Uri u) {
        new Thread(() -> {
            try {
                DocumentFile dl = home.findFile("Download");

                if(dl == null)
                    dl = home.createDirectory("Download");

                ZipInputStream z = new ZipInputStream(
                    getContentResolver().openInputStream(u)
                );

                ZipEntry e;
                byte[] b = new byte[8192];

                while((e = z.getNextEntry()) != null) {
                    String p = e.getName().replace('\\','/');

                    if(p.startsWith("/") || p.contains("../")) {
                        z.closeEntry();
                        continue;
                    }

                    DocumentFile f = ensure(dl,p,e.isDirectory());

                    if(f != null && !e.isDirectory()) {
                        OutputStream o =
                            getContentResolver().openOutputStream(
                                f.getUri(),"wt"
                            );

                        int n;
                        while((n = z.read(b)) > 0) o.write(b,0,n);

                        o.close();
                    }

                    z.closeEntry();
                }

                z.close();

                runOnUiThread(() ->
                    msg("تم فك الضغط داخل Download")
                );

            } catch(Exception e) {
                runOnUiThread(() ->
                    msg("فشل فك الضغط: " + e.getMessage())
                );
            }
        }).start();
    }

    DocumentFile ensure(DocumentFile base,String p,boolean dir) {
        DocumentFile cur = base;
        String[] parts = p.split("/");

        for(int i = 0; i < parts.length; i++) {
            if(parts[i].isEmpty()) continue;

            boolean last = i == parts.length - 1;
            DocumentFile n = cur.findFile(parts[i]);

            if(n == null) {
                n = (last && !dir)
                    ? cur.createFile("application/octet-stream",parts[i])
                    : cur.createDirectory(parts[i]);
            }

            if(n == null) return null;
            cur = n;
        }

        return cur;
    }

    @Override
    public void onBackPressed() {
        if(here != null && home != null &&
            !here.getUri().equals(home.getUri())) {

            DocumentFile p = here.getParentFile();

            if(p != null) {
                here = p;
                showFiles();
                return;
            }
        }

        super.onBackPressed();
    }

    void msg(String s) {
        Toast.makeText(this,s,Toast.LENGTH_LONG).show();
    }
          }
