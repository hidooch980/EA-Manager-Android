package com.molido.eamanager;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

/* loaded from: classes.dex */
public class ApkProvider extends ContentProvider {
    static final String AUTHORITY = "com.molido.eamanager.apkprovider";
    static final String FILE_NAME = "EA-Manager-update.apk";

    static File updateFile(Context context) {
        File file = new File(context.getCacheDir(), "updates");
        if (!file.exists()) {
            file.mkdirs();
        }
        return new File(file, FILE_NAME);
    }

    static Uri updateUri() {
        return Uri.parse("content://com.molido.eamanager.apkprovider/EA-Manager-update.apk");
    }

    @Override // android.content.ContentProvider
    public boolean onCreate() {
        return true;
    }

    @Override // android.content.ContentProvider
    public ParcelFileDescriptor openFile(Uri uri, String str) throws FileNotFoundException {
        if (!FILE_NAME.equals(uri.getLastPathSegment())) {
            throw new FileNotFoundException("unknown file");
        }
        File fileUpdateFile = updateFile(getContext());
        if (!fileUpdateFile.exists()) {
            throw new FileNotFoundException("update file missing");
        }
        return ParcelFileDescriptor.open(fileUpdateFile, 268435456);
    }

    @Override // android.content.ContentProvider
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override // android.content.ContentProvider
    public Cursor query(Uri uri, String[] strArr, String str, String[] strArr2, String str2) {
        MatrixCursor matrixCursor = new MatrixCursor(new String[]{"_display_name", "_size"});
        File fileUpdateFile = updateFile(getContext());
        Object[] objArr = new Object[2];
        objArr[0] = FILE_NAME;
        objArr[1] = Long.valueOf(fileUpdateFile.exists() ? fileUpdateFile.length() : 0L);
        matrixCursor.addRow(objArr);
        return matrixCursor;
    }

    @Override // android.content.ContentProvider
    public Uri insert(Uri uri, ContentValues contentValues) {
        return null;
    }

    @Override // android.content.ContentProvider
    public int delete(Uri uri, String str, String[] strArr) {
        return 0;
    }

    @Override // android.content.ContentProvider
    public int update(Uri uri, ContentValues contentValues, String str, String[] strArr) {
        return 0;
    }
}
