package dev.encore.bydspeed;

import java.io.*;
import java.security.*;
import java.security.spec.*;

/** One background diagnostic connection. Call close to stop its shell helper. */
final class DiagnosticRunner implements Closeable {
    private volatile AdbClient client;
    private volatile boolean closed;
    void run(File files, String apk, String host, int port, AdbClient.LineListener logs) throws Exception {
        if(closed) return;
        AdbClient connection=new AdbClient(key(files)); client=connection;
        if(closed) { connection.close(); return; }
        try {
            logs.line("CONNECT host="+host+" port="+port);
            connection.connect(host,port,message->{
                try { logs.line("ADB "+message); } catch(Exception e) { throw new RuntimeException(e); }
            });
            String command="CLASSPATH="+quote(apk)+" app_process /system/bin --nice-name=byd_vehicle dev.encore.bydspeed.VehicleProbe 2>&1";
            logs.line("HELPER_START"); connection.shell(command,logs); logs.line("HELPER_END");
        } finally { connection.close(); client=null; }
    }
    private static String quote(String s) { return "'"+s.replace("'","'\\''")+"'"; }
    private static KeyPair key(File directory) throws Exception {
        File file=new File(directory,"adb-rsa.bin");
        if(file.exists()) {
            try(DataInputStream in=new DataInputStream(new FileInputStream(file))) {
                byte[] priv=part(in),pub=part(in); KeyFactory f=KeyFactory.getInstance("RSA");
                return new KeyPair(f.generatePublic(new X509EncodedKeySpec(pub)),f.generatePrivate(new PKCS8EncodedKeySpec(priv)));
            }
        }
        KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA"); generator.initialize(2048);
        KeyPair pair=generator.generateKeyPair(); File temp=new File(directory,"adb-rsa.tmp");
        try(DataOutputStream out=new DataOutputStream(new FileOutputStream(temp))) {
            byte[] priv=pair.getPrivate().getEncoded(),pub=pair.getPublic().getEncoded();
            out.writeInt(priv.length); out.write(priv); out.writeInt(pub.length); out.write(pub);
        }
        if(!temp.renameTo(file)) throw new IOException("Cannot save ADB key"); return pair;
    }
    private static byte[] part(DataInputStream in) throws IOException {
        int n=in.readInt(); if(n<1||n>8192) throw new IOException("Invalid ADB key");
        byte[] b=new byte[n]; in.readFully(b); return b;
    }
    public void close() { closed=true; AdbClient c=client; if(c!=null) c.close(); }
}
