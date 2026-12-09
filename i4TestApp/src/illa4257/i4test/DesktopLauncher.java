package illa4257.i4test;

import illa4257.i4Framework.lwjgl3.SDLFramework;
import illa4257.i4Utils.http.WebConnection;
import illa4257.i4Utils.http.WebRequest;
import illa4257.i4Utils.logger.AnsiColoredPrintStreamLogHandler;

import java.io.InputStream;
import java.net.*;
import java.util.Enumeration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static illa4257.i4Utils.http.WebRequest.GET;
import static illa4257.i4test.i4Test.L;

public class DesktopLauncher {

    public static ExecutorService sslPool = Executors.newFixedThreadPool(2);

    public static void main(final String[] args) throws Exception {
        L.registerHandler(new AnsiColoredPrintStreamLogHandler(System.out));
        i4Test.init(new SDLFramework("illa4257.i4Test"));

        if (false) {
            //final WebRequest r = new WebRequest(GET, "https://httpbin.org/stream/16")
            //final WebRequest r = new WebRequest(GET, "http://localhost:63342/")
            final WebRequest r = new WebRequest(GET, "https://10.255.255.1/")
                    ;
            try (final WebConnection c = r.open()) {
                L.d(c.getStatusCode() + " | " + c.getStatus());
                L.d(c.getHeaders());
                final byte[] d = new byte[1024];
                try (final InputStream is = c.getInputStream()) {
                    while (true) {
                        final int l = is.read(d);
                        System.out.println("Read this time: " + l + " bytes");
                        if (l == -1)
                            break;
                        System.out.println(new String(d, 0, l));
                    }
                }

                System.out.println("end");
            }
            return;
        }

        //i4Test.init(new SwingFramework("illa4257.i4Test"));
        //i4Test.init(new AWTFramework("illa4257.i4Test"));
        if (false)
            try (final DatagramSocket s = new DatagramSocket()) {
                s.setReuseAddress(false);
                s.setBroadcast(true);

                //InetSocketAddress g = new InetSocketAddress("239.10.10.10", 34554);
                //InetSocketAddress g = new InetSocketAddress("ff02::1", 34554);
                //s.joinGroup(g, null);
                final byte[] d = new byte[256];
                //s.send(new DatagramPacket(d, d.length, InetAddress.getByName("192.168.1.66"), 1716));
                //s.send(new DatagramPacket(d, d.length, InetAddress.getByName("192.168.0.0"), 1716));
                //s.send(new DatagramPacket(d, d.length, InetAddress.getByName("192.168.0.255"), 1716));
                //s.send(new DatagramPacket(d, d.length, InetAddress.getByName("192.168.1.0"), 1716));
                //s.send(new DatagramPacket(d, d.length, InetAddress.getByName("192.168.1.156"), 34554));
                //s.send(new DatagramPacket(d, d.length, InetAddress.getByName("230.0.0.0"), 1716));
                //s.send(new DatagramPacket(d, d.length, InetAddress.getByName("239.10.10.10"), 1716));
                //s.send(new DatagramPacket(d, d.length, InetAddress.getByName("255.255.255.255"), 1716));


                final Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
                while (e.hasMoreElements()) {
                    final NetworkInterface i = e.nextElement();
                    if (i.isLoopback() || !i.isUp() || !i.supportsMulticast())
                        continue;
                    System.out.println("---");
                    System.out.println(i.getName());
                    System.out.println(i.isPointToPoint());

                    for (final InterfaceAddress addr : i.getInterfaceAddresses()) {
                        final InetAddress b = addr.getBroadcast();
                        if (b == null)
                            continue;
                        System.out.println(" - " + b + " | " + i.getName());
                        s.send(new DatagramPacket(d, d.length, b, 34554));
                    }
                }
            }

        i4Test.start();
        i4Test.framework.mainThread();
    }
}
