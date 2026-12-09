package illa4257.i4Utils;

import illa4257.i4Utils.logger.Level;
import illa4257.i4Utils.logger.i4Logger;

import java.io.File;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;

public class JavaInfo {
    public static final JavaInfo CURRENT;

    static {
        boolean isNative = false;
        try {
            isNative = (boolean) Class.forName("org.graalvm.nativeimage.ImageInfo").getMethod("inImageCode").invoke(null);
        } catch (final Throwable ex) {
            if (!(ex instanceof ClassNotFoundException)) {
                i4Logger.INSTANCE.d(ex);
            }
        }
        String home = System.getProperty("java.home");
        CURRENT = new JavaInfo(
                getVersion(System.getProperty("java.version")),
                Arch.JVM,
                File.pathSeparator,
                home != null ? new File(home) : null,
                home != null ? new File(home, "bin/" + (Arch.JVM.IS_WINDOWS ? "java.exe" : "java")) : null,
                System.getProperty("java.vendor", "Unknown"),
                getDistribution(
                        System.getProperty("java.vendor"),
                        System.getProperty("java.vendor.version"),
                        System.getProperty("java.runtime.name"),
                        Arch.JVM
                ),
                isNative
        );
    }

    public final SemVer version;
    public final int majorVersion;
    public final Arch arch;
    public final String pathSeparator;
    public final File homeFile, exeFile;
    public final Distribution distribution;
    public final String vendor;

    public final boolean canLoadClass, canLoadDex, canDynamicLoad;

    public enum Distribution {
        /// Dalvik
        DALVIK("Dalvik"),

        /// OpenJDK
        OPEN_JDK("OpenJDK"),
        /// AdoptOpenJDK
        ADOPT_OPEN_JDK("AdoptOpenJDK"),
        /// Eclipse Temurin
        ECLIPSE_TEMURIN("Eclipse Temurin"),

        /// CheerpJ
        CHEERPJ("CheerpJ"),

        /// GraalVM
        GRAALVM("GraalVM"),
        LIBERICA_NIK("Liberica NIK"),

        /// Oracle
        ORACLE("Oracle"),

        UNKNOWN("Unknown");

        public final String displayName;

        Distribution(final String displayName) {
            this.displayName = displayName;
        }
    }

    public JavaInfo(final SemVer version, final Arch arch, final String pathSeparator, final File homeFile, final File exeFile, final String vendor, final Distribution distribution, final boolean inNative) {
        this.version = version;
        this.majorVersion = version.major;
        this.arch = arch;
        this.pathSeparator = pathSeparator;
        this.homeFile = homeFile;
        this.exeFile = exeFile;
        this.vendor = vendor;
        this.distribution = distribution;

        if (inNative)
            canLoadClass = canLoadDex = false;
        else {
            canLoadDex = distribution == Distribution.DALVIK;
            canLoadClass = !canLoadDex;
        }
        canDynamicLoad = canLoadClass || canLoadDex;
    }

    public static Distribution getDistribution(String vendor, String vendorVersion, String runtimeName, final Arch arch) {
        if (vendor == null)
            vendor = "null";
        if (arch != null && arch.IS_CHEERPJ)
            return Distribution.CHEERPJ;
        final String vendorL = vendor.toLowerCase();
        runtimeName = runtimeName != null ? runtimeName.toLowerCase() : "null";
        vendorVersion = vendorVersion != null ? vendorVersion.toLowerCase().replace("_", "-") : "null";
        switch (vendorL) {
            case "temurin":
            case "eclipse adoptium":
                return Distribution.ECLIPSE_TEMURIN;
            case "adoptopenjdk":
                return Distribution.ADOPT_OPEN_JDK;
            case "oracle corporation":
                if (vendorVersion.contains("graalvm"))
                    return Distribution.GRAALVM;
                if (runtimeName.contains("java(tm) se"))
                    return Distribution.ORACLE;
                break;
            case "bellsoft":
                if (vendorVersion.contains("liberica-nik"))
                    return Distribution.LIBERICA_NIK;
                break;
        }

        vendor = vendor.toLowerCase();
        if (vendor.contains("graalvm") || vendorVersion.contains("graalvm"))
            return Distribution.GRAALVM;
        if (runtimeName.equals("openjdk runtime environment"))
            return Distribution.OPEN_JDK;
        if (runtimeName.equals("android runtime"))
            return Distribution.DALVIK;
        i4Logger.INSTANCE.log(Level.WARN, "Unknown java distribution: " + vendor + " / " + vendorVersion + " / " + runtimeName);
        return Distribution.UNKNOWN;
    }

    public static SemVer getVersion(String version) {
        if (version.startsWith("1."))
            version = version.substring(2);
        return new SemVer(version);
    }

    public static JavaInfo check(final File java) throws Exception {
        if (!java.exists())
            throw new Exception("Not exist!");
        final File e;
        if (java.isFile())
            e = java;
        else {
            final File t1 = new File(java, Arch.JVM.IS_WINDOWS ? "java.exe" : "java"), t2 = new File(java, Arch.JVM.IS_WINDOWS ? "bin/java.exe" : "bin/java");
            if (t1.exists() && t1.isFile())
                e = t1;
            else if (t2.exists() && t2.isFile())
                e = t2;
            else
                throw new Exception("Not exist!");
        }
        final ProcessBuilder b = new ProcessBuilder(e.getAbsolutePath(), "-XshowSettings:properties", "-version");
        final Process p = b.start();
        final ConcurrentHashMap<String, String> variables = new ConcurrentHashMap<>();
        final Thread processKiller = new Thread(() -> {
            try {
                Thread.sleep(15000);
                p.destroyForcibly();
            } catch (final InterruptedException ignored) {
            } catch (final Exception ex) {
                i4Logger.INSTANCE.log(ex);
            }
        });
        processKiller.setName("Process Killer");
        processKiller.start();
        try (final Scanner s = new Scanner(p.getInputStream())) {
            scan(variables, s);
        }
        try (final Scanner s = new Scanner(p.getErrorStream())) {
            scan(variables, s);
        }
        try {
            p.waitFor();
            processKiller.interrupt();
        } catch (final Exception ex) {
            p.destroyForcibly();
            i4Logger.INSTANCE.log(ex);
        }

        if (
                !variables.containsKey("os.name") ||
                !variables.containsKey("os.version") ||
                !variables.containsKey("os.arch") ||
                !variables.containsKey("java.vendor") ||
                !variables.containsKey("path.separator") ||
                !variables.containsKey("java.specification.version")
        )
            throw new Exception("No information.");
        if (variables.get("java.specification.version").startsWith("1."))
            variables.put("java.specification.version", variables.get("java.specification.version").substring(2));

        final Arch arch = new Arch(
                variables.get("os.name"),
                variables.get("os.version"),
                variables.get("os.arch"),
                variables.get("java.vendor")
        );

        return new JavaInfo(
                getVersion(variables.get("java.specification.version")),
                arch,
                variables.get("path.separator"),
                variables.containsKey("java.home") ? new File(variables.get("java.home")) : null,
                e,
                Str.or(variables.get("java.vendor"), "Unknown"),
                getDistribution(
                        variables.get("java.vendor"),
                        variables.get("java.vendor.version"),
                        variables.get("java.runtime.name"),
                        arch
                ),
                false
        );
    }

    private static void scan(final ConcurrentHashMap<String, String> vars, final Scanner s) {
        String l, k;
        while (s.hasNextLine()) {
            l = s.nextLine();
            if (!l.contains("="))
                continue;
            if (l.startsWith(" ") || l.startsWith("\t")) {
                int i = 1;
                for (; i < l.length(); i++)
                    if (l.charAt(i) != ' ' && l.charAt(i) != '\t')
                        break;
                l = l.substring(i);
            }
            int i = l.indexOf('=');
            k = l.substring(0, i);
            l = l.substring(i + 1);
            if (k.endsWith(" ") || k.endsWith("\t")) {
                for (i = k.length() - 2; i >= 0; i--)
                    if (k.charAt(i) != ' ' && k.charAt(i) != '\t')
                        break;
                k = k.substring(0, i + 1);
            }
            if (k.isEmpty())
                continue;
            if (l.startsWith(" ") || l.startsWith("\t")) {
                for (i = 1; i < l.length(); i++)
                    if (l.charAt(i) != ' ' && l.charAt(i) != '\t')
                        break;
                l = l.substring(i);
            }
            vars.put(k, l);
        }
    }
}