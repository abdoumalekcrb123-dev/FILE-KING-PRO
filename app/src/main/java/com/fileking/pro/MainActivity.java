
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

    private static final int PICK_FOLDER = 100;
    private static final int PICK_ZIP = 101;

    private LinearLayout list;
    private TextView location;
    private DocumentFile home, current;

    private final int background = Color.rgb(9,13,24);
    private final int panel = Color.rgb(20,30,50);
    private final int cyan = Color.rgb(57,213,255);

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUI();

        String saved = getPreferences(0)
                .getString("storage", null);

        if (saved == null) {
            chooseFolder();
        } else {
            try {
                home = DocumentFile.fromTreeUri(
                        this, Uri.parse(saved));
                current = home;
                refresh();
            } catch (Exception e) {
                chooseFolder();
            }
        }
    }

    private void buildUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(12,12,12,12);
        root.setBackgroundColor(background);
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("👑 FILE KING PRO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER);
        title.setPadding(5,15,5,15);
        title.setTypeface(null,1);
        root.addView(title);

        location = new TextView(this);
        location.setTextColor(cyan);
        location.setTextSize(14);
        location.setPadding(8,12,8,12);
        root.addView(location);

        LinearLayout buttons = new LinearLayout(this);
        addButton(buttons,"المجلد",v -> chooseFolder());
        addButton(buttons,"＋ مجلد",v -> createFolder());
        root.addView(buttons);

        LinearLayout archives = new LinearLayout(this);
        addButton(archives,"ضغط ZIP",v -> createZip());
        addButton(archives,"فك ZIP",v -> chooseZip());
        root.addView(archives);

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(1);
        scroll.addView(list);

        root.addView(scroll,
                new LinearLayout.LayoutParams(
                        -1,0,1));

        TextView footer = new TextView(this);
        footer.setText("FILE MANAGER • ARCHIVE MANAGER");
        footer.setTextColor(Color.GRAY);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(5,15,5,10);
        root.addView(footer);
    }

    private void addButton(LinearLayout row,
                           String text,
                           View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setBackgroundTintList(
                android.content.res.ColorStateList
                        .valueOf(panel));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(0,52,1);

        params.setMargins(3,4,3,4);
        row.addView(button,params);
        button.setOnClickListener(listener);
    }

    private void chooseFolder() {
        Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT_TREE);

        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION |
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION |
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        startActivityForResult(intent,PICK_FOLDER);
    }

    @Override
    protected void onActivityResult(
            int request, int result, Intent data) {

        super.onActivityResult(request,result,data);

        if (result != RESULT_OK || data == null)
            return;

        Uri uri = data.getData();

        if (request == PICK_FOLDER) {
            try {
                getContentResolver()
                        .takePersistableUriPermission(
                                uri,
                                data.getFlags() & 3);

                getPreferences(0).edit()
                        .putString("storage",uri.toString())
                        .apply();

                home = DocumentFile.fromTreeUri(this,uri);
                current = home;
                refresh();

            } catch (Exception e) {
                message("تعذر فتح المجلد");
            }
        }

        if (request == PICK_ZIP) {
            extractZip(uri);
        }
    }

    private void refresh() {
        if (current == null) return;

        location.setText("📁 " +
                (current == home
                        ? "التخزين المختار"
                        : current.getName()));

        list.removeAllViews();

        DocumentFile[] files = current.listFiles();

        Arrays.sort(files,(a,b) -> {
            if (a.isDirectory() != b.isDirectory())
                return a.isDirectory() ? -1 : 1;

            String x = a.getName() == null ? "" : a.getName();
            String y = b.getName() == null ? "" : b.getName();

            return x.compareToIgnoreCase(y);
        });

        if (files.length == 0) {
            TextView empty = new TextView(this);
            empty.setText("هذا المجلد فارغ");
            empty.setTextColor(Color.GRAY);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(10,50,10,50);
            list.addView(empty);
            return;
        }

        for (DocumentFile file : files) {
            addFileRow(file);
        }
    }

    private void addFileRow(DocumentFile file) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(12,14,12,14);
        row.setBackgroundColor(panel);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1,-2);
        params.setMargins(0,0,0,7);
        list.addView(row,params);

        TextView icon = new TextView(this);
        icon.setText(file.isDirectory() ? "📁" : "📄");
        icon.setTextSize(23);
        row.addView(icon);

        TextView name = new TextView(this);
        name.setText("  " + file.getName());
        name.setTextColor(Color.WHITE);
        name.setTextSize(15);
        row.addView(name,
                new LinearLayout.LayoutParams(0,-2,1));

        TextView menu = new TextView(this);
        menu.setText("⋮");
        menu.setTextColor(cyan);
        menu.setTextSize(25);
        row.addView(menu);

        row.setOnClickListener(v -> {
            if (file.isDirectory()) {
                current = file;
                refresh();
            } else {
                showOptions(file);
            }
        });

        menu.setOnClickListener(v -> showOptions(file));
    }

    private void showOptions(DocumentFile file) {
        String[] options = {
                "فتح",
                "إعادة تسمية",
                "حذف",
                "معلومات"
        };

        new AlertDialog.Builder(this)
                .setTitle(file.getName())
                .setItems(options,(dialog,which) -> {
                    if (which == 0) {
                        if (file.isDirectory()) {
                            current = file;
                            refresh();
                        } else {
                            openFile(file);
                        }
                    }

                    if (which == 1) renameFile(file);
                    if (which == 2) deleteFile(file);
                    if (which == 3) {
                        message("الحجم: " +
                                file.length() + " bytes");
                    }
                })
                .show();
    }

    private void openFile(DocumentFile file) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(file.getUri(),"*/*");
        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            startActivity(intent);
        } catch (Exception e) {
            message("لا يوجد تطبيق مناسب لفتح الملف");
        }
    }

    private void createFolder() {
        EditText input = new EditText(this);
        input.setHint("اسم المجلد");

        new AlertDialog.Builder(this)
                .setTitle("إنشاء مجلد")
                .setView(input)
                .setPositiveButton("إنشاء",(d,w) -> {
                    String name = input.getText()
                            .toString().trim();

                    if (!name.isEmpty()) {
                        DocumentFile created =
                                current.createDirectory(name);

                        message(created == null
                                ? "تعذر إنشاء المجلد"
                                : "تم إنشاء المجلد");

                        refresh();
                    }
                })
                .setNegativeButton("إلغاء",null)
                .show();
    }

    private void renameFile(DocumentFile file) {
        EditText input = new EditText(this);
        input.setText(file.getName());

        new AlertDialog.Builder(this)
                .setTitle("إعادة تسمية")
                .setView(input)
                .setPositiveButton("حفظ",(d,w) -> {
                    String name = input.getText()
                            .toString().trim();

                    if (!name.isEmpty()) {
                        if (!file.renameTo(name))
                            message("فشلت إعادة التسمية");
                        refresh();
                    }
                })
                .setNegativeButton("إلغاء",null)
                .show();
    }

    private void deleteFile(DocumentFile file) {
        new AlertDialog.Builder(this)
                .setTitle("تأكيد الحذف")
                .setMessage("هل تريد حذف هذا العنصر؟")
                .setPositiveButton("حذف",(d,w) -> {
                    if (!file.delete())
                        message("تعذر الحذف");

                    refresh();
                })
                .setNegativeButton("إلغاء",null)
                .show();
    }

    private void createZip() {
        DocumentFile[] files = current.listFiles();

        if (files.length == 0) {
            message("المجلد فارغ");
            return;
        }

        EditText input = new EditText(this);
        input.setText("Archive.zip");

        new AlertDialog.Builder(this)
                .setTitle("اسم الأرشيف")
                .setView(input)
                .setPositiveButton("ضغط",(d,w) -> {
                    String name = input.getText()
                            .toString().trim();

                    if (name.isEmpty()) return;
                    if (!name.toLowerCase().endsWith(".zip"))
                        name += ".zip";

                    final String archiveName = name;
                    final DocumentFile folder = current;

                    new Thread(() ->
                            makeZip(folder,archiveName)
                    ).start();
                })
                .setNegativeButton("إلغاء",null)
                .show();
    }

    private void makeZip(DocumentFile folder,String name) {
        try {
            DocumentFile output =
                    folder.createFile("application/zip",name);

            if (output == null)
                throw new IOException("Cannot create archive");

            OutputStream stream =
                    getContentResolver()
                            .openOutputStream(output.getUri());

            if (stream == null)
                throw new IOException("Cannot open archive");

            ZipOutputStream zip =
                    new ZipOutputStream(stream);

            byte[] buffer = new byte[8192];

            for (DocumentFile file : folder.listFiles()) {
                if (!file.getUri().equals(output.getUri())) {
                    addToZip(file,file.getName(),zip,buffer);
                }
            }

            zip.close();

            runOnUiThread(() -> {
                message("تم إنشاء الأرشيف: " + name);
                refresh();
            });

        } catch (Exception e) {
            runOnUiThread(() ->
                    message("فشل الضغط: " + e.getMessage()));
        }
    }

    private void addToZip(
            DocumentFile file,
            String entryName,
            ZipOutputStream zip,
            byte[] buffer) throws IOException {

        if (file.isDirectory()) {
            DocumentFile[] children = file.listFiles();

            if (children.length == 0) {
                zip.putNextEntry(
                        new ZipEntry(entryName + "/"));
                zip.closeEntry();
            }

            for (DocumentFile child : children) {
                addToZip(child,
                        entryName + "/" + child.getName(),
                        zip,buffer);
            }

        } else {
            zip.putNextEntry(new ZipEntry(entryName));

            InputStream input =
                    getContentResolver()
                            .openInputStream(file.getUri());

            if (input == null)
                throw new IOException("Cannot read file");

            int count;
            while ((count = input.read(buffer)) != -1) {
                zip.write(buffer,0,count);
            }

            input.close();
            zip.closeEntry();
        }
    }

    private void chooseZip() {
        Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");

        startActivityForResult(intent,PICK_ZIP);
    }

    private void extractZip(Uri uri) {
        new Thread(() -> {
            try {
                DocumentFile download =
                        home.findFile("Download");

                if (download == null) {
                    download = home.createDirectory("Download");
                }

                if (download == null)
                    throw new IOException("Download folder unavailable");

                InputStream input =
                        getContentResolver().openInputStream(uri);

                if (input == null)
                    throw new IOException("Cannot read ZIP");

                ZipInputStream zip = new ZipInputStream(input);
                ZipEntry entry;
                byte[] buffer = new byte[8192];

                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName()
                            .replace('\\','/');

                    if (name.startsWith("/") ||
                            name.contains("../")) {
                        zip.closeEntry();
                        continue;
                    }

                    DocumentFile target =
                            createZipEntry(download,name,
                                    entry.isDirectory());

                    if (target != null && !entry.isDirectory()) {
                        OutputStream output =
                                getContentResolver()
                                        .openOutputStream(
                                                target.getUri());

                        if (output == null)
                            throw new IOException("Cannot write file");

                        int count;
                        while ((count = zip.read(buffer)) != -1) {
                            output.write(buffer,0,count);
                        }

                        output.close();
                    }

                    zip.closeEntry();
                }

                zip.close();

                runOnUiThread(() -> {
                    message("تم فك الضغط داخل Download");
                    refresh();
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        message("فشل فك الضغط: " + e.getMessage()));
            }
        }).start();
    }

    private DocumentFile createZipEntry(
            DocumentFile base,
            String path,
            boolean directory) {

        DocumentFile currentFolder = base;
        String[] parts = path.split("/");

        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;

            boolean last = i == parts.length - 1;
            DocumentFile next =
                    currentFolder.findFile(parts[i]);

            if (next == null) {
                if (last && !directory) {
                    next = currentFolder.createFile(
                            "application/octet-stream",
                            parts[i]);
                } else {
                    next = currentFolder.createDirectory(
                            parts[i]);
                }
            }

            if (next == null) return null;
            currentFolder = next;
        }

        return currentFolder;
    }

    @Override
    public void onBackPressed() {
        if (current != null && home != null &&
                !current.getUri().equals(home.getUri())) {

            DocumentFile parent = current.getParentFile();

            if (parent != null) {
                current = parent;
                refresh();
                return;
            }
        }

        super.onBackPressed();
    }

    private void message(String text) {
        Toast.makeText(this,text,Toast.LENGTH_LONG).show();
    }
            }
                                          
