package utils;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;
public class DeviceUtils {
    public static String getLocalIpAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr.getHostAddress().contains(":")) continue;
                    return addr.getHostAddress();
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            System.err.println("[ERROR] Could not get IP address: " + e.getMessage());
            return "Unknown";
        }
    }
    public static String getDeviceInfo() {
        StringBuilder info = new StringBuilder();
        String os = System.getProperty("os.name", "Unknown OS");
        String osVersion = System.getProperty("os.version", "");
        String osArch = System.getProperty("os.arch", "");
        String userName = System.getProperty("user.name", "Unknown User");
        info.append(os);
        if (!osVersion.isEmpty()) {
            info.append(" ").append(osVersion);
        }
        if (!osArch.isEmpty()) {
            info.append(" (").append(osArch).append(")");
        }
        info.append(" - ").append(userName);
        try {
            String hostname = InetAddress.getLocalHost().getHostName();
            info.append("@").append(hostname);
        } catch (Exception e) {
        }
        return info.toString();
    }
    public static String getOperatingSystem() {
        return System.getProperty("os.name", "Unknown");
    }
    public static String getJavaVersion() {
        return System.getProperty("java.version", "Unknown");
    }
    public static String getHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "Unknown";
        }
    }
    public static String getMacAddress() {
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            NetworkInterface ni = NetworkInterface.getByInetAddress(localHost);
            if (ni != null) {
                byte[] hardwareAddress = ni.getHardwareAddress();
                if (hardwareAddress != null) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < hardwareAddress.length; i++) {
                        sb.append(String.format("%02X%s", hardwareAddress[i],
                            (i < hardwareAddress.length - 1) ? "-" : ""));
                    }
                    return sb.toString();
                }
            }
        } catch (Exception e) {
            System.err.println("[ERROR] Could not get MAC address: " + e.getMessage());
        }
        return "Unknown";
    }
}
