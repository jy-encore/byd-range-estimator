package dev.encore.bydspeed;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.*;

/** Persistent rolling logs; exports all retained sessions as one archive. */
final class SessionLog implements Closeable {
    private final File directory;
    private File current;
    private FileOutputStream output;
    private int sequence;
    SessionLog(File files) throws IOException {
        directory=new File(files,"diagnostic-logs");
        if(!directory.isDirectory()&&!directory.mkdirs()) throw new IOException("Cannot create log directory");
        rotate();
    }
    private void rotate() throws IOException {
        if(output!=null) output.close();
        String stamp=new SimpleDateFormat("yyyyMMdd-HHmmss-SSS",Locale.ROOT).format(new Date());
        current=new File(directory,stamp+"-"+(sequence++)+".log");
        output=new FileOutputStream(current,true);
        File[] files=directory.listFiles((dir,name)->name.endsWith(".log"));
        if(files!=null) {
            Arrays.sort(files,Comparator.comparing(File::getName));
            for(int i=0;i<files.length-12;i++) if(!files[i].equals(current)&&!files[i].delete())
                throw new IOException("Cannot rotate old log: "+files[i].getName());
        }
    }
    synchronized String append(String text) throws IOException {
        if(output==null) throw new IOException("Log closed");
        if(current.length()>=8*1024*1024) rotate();
        String line=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ",Locale.ROOT).format(new Date())+" "+text+"\n";
        output.write(line.getBytes(StandardCharsets.UTF_8)); output.flush();
        return line;
    }
    synchronized void export(OutputStream destination) throws IOException {
        if(output!=null) output.flush();
        File[] files=directory.listFiles((dir,name)->name.endsWith(".log"));
        if(files==null) throw new IOException("Cannot list logs");
        Arrays.sort(files,Comparator.comparing(File::getName));
        try(ZipOutputStream zip=new ZipOutputStream(destination)) {
            byte[] bytes=new byte[16384];
            for(File file:files) {
                zip.putNextEntry(new ZipEntry(file.getName()));
                try(InputStream input=new FileInputStream(file)) { int n; while((n=input.read(bytes))!=-1) zip.write(bytes,0,n); }
                zip.closeEntry();
            }
        }
    }
    public synchronized void close() throws IOException { if(output!=null) { output.close(); output=null; } }
}
