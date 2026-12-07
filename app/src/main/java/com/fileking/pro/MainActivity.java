
package com.fileking.pro;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import androidx.documentfile.provider.DocumentFile;
import java.io.*;
import java.util.zip.*;

public class MainActivity extends Activity {

    private LinearLayout layout;
    private LinearLayout filesLayout;
    private DocumentFile currentFolder;

    private static final int PICK_FOLDER = 100;
    private static final int PICK_ZIP = 101;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(0xFF090D18);
        getWindow().setNavigationBarColor(0xFF090D18);

        ScrollView scroll = new ScrollView(this);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16, 16, 16, 16);
        layout.setBackgroundColor(0xFF090D18);

        scroll.addView(layout);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("FILE KING PRO");
        title.setTextSize(26);
        title.setTextColor(0xFF39D5FF);
        title.setPadding(0, 15, 0, 20);
        layout.addView(title);

        Button choose = new Button(this);
        choose.setText("اختيار مجلد التخزين");
        layout.addView(choose);
        choose.setOnClickListener(v -> chooseFolder());

        Button extract = new Button(this);
        extract.setText("استخراج ملف ZIP");
        layout.addView(extract);
        extract.setOnClickListener(v -> chooseZip());

        Button create = new Button(this);
        create.setText("إنشاء مجلد");
        layout.addView(create);
        create.setOnClickListener(v -> createFolder());

        Button zip = new Button(this);
        zip.setText("ضغط المجلد إلى ZIP");
        layout.addView(zip);
        zip.setOnClickListener(v -> compressFolder());

        filesLayout = new LinearLayout(this);
        filesLayout.setOrientation(LinearLayout.VERTICAL);
        layout.addView(filesLayout);
    }

    private void chooseFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        startActivityForResult(intent, PICK_FOLDER);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        Uri uri = data.getData();
        if (uri == null) return;

        if (requestCode == PICK_FOLDER) {
            try {
                int flags = data.getFlags() &
                    (Intent.FLAG_GRANT_READ_URI_PERMISSION |
                     Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

                getContentResolver().takePersistableUriPermission(uri, flags);

                currentFolder = DocumentFile.fromTreeUri(this, uri);
                showFiles();

            } catch (Exception e) {
                toast("تعذر الوصول إلى المجلد");
            }
        }

        if (requestCode == PICK_ZIP) {
            extractZip(uri);
        }
    }

    private void showFiles() {
        if (currentFolder == null) return;

        filesLayout.removeAllViews();

        TextView path = new TextView(this);
        path.setText("📁 " + currentFolder.getName());
        path.setTextColor(0xFFFFFFFF);
        path.setTextSize(18);
        path.setPadding(0, 20, 0, 12);
        filesLayout.addView(path);

        DocumentFile[] files = currentFolder.listFiles();

        for (DocumentFile file : files) {
            Button item = new Button(this);

            String name = file.getName() == null
                ? "ملف بدون اسم" : file.getName();

            item.setText((file.isDirectory() ? "📁 " : "📄 ") + name);
            filesLayout.addView(item);

            item.setOnClickListener(v -> {
                if (file.isDirectory()) {
                    currentFolder = file;
                    showFiles();
                } else {
                    openFile(file);
                }
            });

            item.setOnLongClickListener(v -> {
                showFileOptions(file);
                return true;
            });
        }

        Button back = new Button(this);
        back.setText("تحديث الملفات");
        filesLayout.addView(back);
        back.setOnClickListener(v -> showFiles());
    }

    private void createFolder() {
        if (currentFolder == null) {
            toast("اختر مجلد التخزين أولاً");
            return;
        }

        EditText input = new EditText(this);

        new AlertDialog.Builder(this)
            .setTitle("اسم المجلد الجديد")
            .setView(input)
            .setPositiveButton("إنشاء", (d, w) -> {
                String name = input.getText().toString().trim();

                if (name.isEmpty()) {
                    toast("اكتب اسم المجلد");
                    return;
                }

                DocumentFile result = currentFolder.createDirectory(name);

                if (result != null) {
                    toast("تم إنشاء المجلد");
                    showFiles();
                } else {
                    toast("تعذر إنشاء المجلد");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void showFileOptions(DocumentFile file) {
        String[] options = {"فتح", "إعادة تسمية", "حذف"};

        new AlertDialog.Builder(this)
            .setTitle(file.getName())
            .setItems(options, (d, which) -> {
                if (which == 0) {
                    if (file.isDirectory()) {
                        currentFolder = file;
                        showFiles();
                    } else {
                        openFile(file);
                    }
                }

                if (which == 1) renameFile(file);

                if (which == 2) {
                    new AlertDialog.Builder(this)
                        .setMessage("هل تريد حذف هذا العنصر؟")
                        .setPositiveButton("حذف", (a, b) -> {
                            if (file.delete()) {
                                toast("تم الحذف");
                                showFiles();
                            } else {
                                toast("تعذر الحذف");
                            }
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
                }
            })
            .show();
    }

    private void renameFile(DocumentFile file) {
        EditText input = new EditText(this);
        input.setText(file.getName());

        new AlertDialog.Builder(this)
            .setTitle("إعادة التسمية")
            .setView(input)
            .setPositiveButton("حفظ", (d, w) -> {
                String name = input.getText().toString().trim();

                if (!name.isEmpty() && file.renameTo(name)) {
                    toast("تم تغيير الاسم");
                    showFiles();
                } else {
                    toast("تعذرت إعادة التسمية");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void openFile(DocumentFile file) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(file.getUri(), "*/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            toast("لا يوجد تطبيق لفتح هذا الملف");
        }
    }

    private void chooseZip() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/zip");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_ZIP);
    }

    private void extractZip(Uri uri) {
        if (currentFolder == null) {
            toast("اختر مجلد التخزين أولاً");
            return;
        }

        try {
            DocumentFile download = currentFolder.findFile("Download");

            if (download == null) {
                download = currentFolder.createDirectory("Download");
            }

            if (download == null) {
                toast("تعذر إنشاء مجلد Download");
                return;
            }

            InputStream input = getContentResolver().openInputStream(uri);
            if (input == null) throw new IOException("Input unavailable");

            ZipInputStream zip = new ZipInputStream(input);
            ZipEntry entry;
            byte[] buffer = new byte[8192];

            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();

                if (name.contains("..") || name.startsWith("/")) {
                    zip.closeEntry();
                    continue;
                }

                if (entry.isDirectory()) {
                    zip.closeEntry();
                    continue;
                }

                int slash = name.lastIndexOf('/');
                String fileName = slash >= 0
                    ? name.substring(slash + 1) : name;

                if (fileName.isEmpty()) {
                    zip.closeEntry();
                    continue;
                }

                DocumentFile output = download.createFile(
                    "application/octet-stream", fileName
                );

                if (output != null) {
                    OutputStream out = getContentResolver()
                        .openOutputStream(output.getUri());

                    if (out != null) {
                        int length;
                        while ((length = zip.read(buffer)) > 0) {
                            out.write(buffer, 0, length);
                        }
                        out.close();
                    }
                }

                zip.closeEntry();
            }

            zip.close();
            toast("تم استخراج الملفات في Download");
            showFiles();

        } catch (Exception e) {
            toast("حدث خطأ أثناء استخراج ZIP");
        }
    }

    private void compressFolder() {
        if (currentFolder == null) {
            toast("اختر مجلد التخزين أولاً");
            return;
        }

        EditText input = new EditText(this);
        input.setHint("اسم ملف ZIP");

        new AlertDialog.Builder(this)
            .setTitle("إنشاء ملف مضغوط")
            .setView(input)
            .setPositiveButton("ضغط", (d, w) -> {
                String name = input.getText().toString().trim();

                if (name.isEmpty()) name = "Archive";

                if (!name.toLowerCase().endsWith(".zip")) {
                    name += ".zip";
                }

                try {
                    DocumentFile output = currentFolder.createFile(
                        "application/zip", name
                    );

                    if (output == null) {
                        toast("تعذر إنشاء ملف ZIP");
                        return;
                    }

                    OutputStream out = getContentResolver()
                        .openOutputStream(output.getUri());

                    if (out == null) throw new IOException("Output unavailable");

                    ZipOutputStream zip = new ZipOutputStream(out);

                    for (DocumentFile file : currentFolder.listFiles()) {
                        if (!file.getUri().equals(output.getUri())) {
                            addToZip(file, file.getName(), zip);
                        }
                    }

                    zip.close();
                    toast("تم إنشاء ملف ZIP");
                    showFiles();

                } catch (Exception e) {
                    toast("فشل ضغط الملفات");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void addToZip(
        DocumentFile file,
        String name,
        ZipOutputStream zip
    ) throws Exception {

        if (file.isDirectory()) {
            for (DocumentFile child : file.listFiles()) {
                addToZip(child, name + "/" + child.getName(), zip);
            }
        } else {
            InputStream in = getContentResolver()
                .openInputStream(file.getUri());

            if (in == null) return;

            zip.putNextEntry(new ZipEntry(name));

            byte[] buffer = new byte[8192];
            int length;

            while ((length = in.read(buffer)) > 0) {
                zip.write(buffer, 0, length);
            }

            in.close();
            zip.closeEntry();
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
                    }
