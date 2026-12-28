package id.waktu.lokal;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public class ApkProvider extends ContentProvider {
 static final Uri URI=Uri.parse("content://id.waktu.lokal.updates/update.apk");
 static final String MIME="application/vnd.android.package-archive";
 public boolean onCreate(){return true;}
 public String getType(Uri uri){return URI.equals(uri)?MIME:null;}
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!URI.equals(uri)||!"r".equals(mode))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(Updates.file(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Cursor query(Uri uri,String[] columns,String selection,String[] args,String sort){
  if(!URI.equals(uri))return null;
  if(columns==null)columns=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor result=new MatrixCursor(columns);
  MatrixCursor.RowBuilder row=result.newRow();
  for(String key:columns){
   if(key.equals(OpenableColumns.DISPLAY_NAME))row.add("Waktu.apk");
   else if(key.equals(OpenableColumns.SIZE))row.add(Updates.file(getContext()).length());
   else row.add(null);
  }
  return result;
 }
 public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
 public int delete(Uri uri,String s,String[] a){throw new UnsupportedOperationException();}
 public int update(Uri uri,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
