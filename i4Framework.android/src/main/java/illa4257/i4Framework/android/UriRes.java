package illa4257.i4Framework.android;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import illa4257.i4Framework.base.res.Res;

import java.io.*;
import java.nio.file.Path;
import java.util.Objects;

public class UriRes implements Res {
    public final Uri uri;
    public final ContentResolver resolver;

    public UriRes(final Context context, final Uri uri)  {
        this.uri = uri;
        this.resolver = context.getContentResolver();
    }

    @Override
    public String getMimeType() {
        return resolver.getType(uri);
    }

    @Override
    public InputStream openInputStream() throws IOException {
        return resolver.openInputStream(uri);
    }

    @Override
    public OutputStream openOutputStream() throws IOException {
        return resolver.openOutputStream(uri);
    }

    @Override
    public boolean delete() {
        try {
            return DocumentsContract.deleteDocument(resolver, uri);
        } catch (final FileNotFoundException ignored) {
            return false;
        }
    }

    @Override
    public String getName() {
        if (ContentResolver.SCHEME_FILE.equalsIgnoreCase(uri.getScheme()))
            return new File(Objects.requireNonNull(uri.getPath())).getName();
        if (ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()))
            try (final Cursor c = resolver.query(uri, null, null, null, null)) {
                if (c != null && c.moveToFirst())
                    return c.getString(c.getColumnIndex(OpenableColumns.DISPLAY_NAME));
            }
        return null;
    }

    @Override
    public Path toPath() {
        return new File(Objects.requireNonNull(uri.getPath())).toPath();
    }
}
