package com.enderlink.client;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.SecureRandom;
import java.util.Properties;

import com.enderlink.identity.Machine;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 客户端身份文件：config/enderlink-identity.properties（secret + installId）。 */
@SideOnly(Side.CLIENT)
public final class ClientIdentity {

    private static File file;
    private static String secret = "";
    private static String installId = "";
    private static String token = "";
    private static String account = "";
    private static String machineRaw = "";

    private ClientIdentity() {
    }

    public static void load() {
        Minecraft mc = Minecraft.getMinecraft();
        file = new File(mc.mcDataDir, "config/enderlink-identity.properties");
        Properties p = new Properties();
        if (file.exists()) {
            try (InputStream in = new FileInputStream(file)) {
                p.load(in);
            } catch (Exception e) {
                System.err.println("[EnderLink] 读取身份文件失败: " + e);
            }
        }
        secret = p.getProperty("secret", "");
        installId = p.getProperty("installId", "");
        boolean dirty = false;
        if (secret.isEmpty()) {
            secret = randomHex(32);
            dirty = true;
        }
        if (installId.isEmpty()) {
            installId = randomHex(16);
            dirty = true;
        }
        if (dirty) {
            try {
                if (file.getParentFile() != null) {
                    file.getParentFile().mkdirs();
                }
                p.setProperty("secret", secret);
                p.setProperty("installId", installId);
                try (OutputStream out = new FileOutputStream(file)) {
                    p.store(out, "EnderLink identity - do not copy to another computer");
                }
            } catch (Exception e) {
                System.err.println("[EnderLink] 写入身份文件失败: " + e);
            }
        }
        refresh();
    }

    public static void refresh() {
        Minecraft mc = Minecraft.getMinecraft();
        account = mc.getSession() == null ? "player" : mc.getSession().getUsername();
        machineRaw = Machine.raw(installId);
        token = Machine.derive(secret, machineRaw, account);
    }

    public static String token() {
        if (token == null || token.isEmpty()) {
            refresh();
        }
        return token;
    }

    public static String account() {
        return account == null ? "" : account;
    }

    public static String machineShort() {
        String raw = machineRaw;
        return raw.length() <= 8 ? raw : Machine.sha256(raw).substring(0, 12);
    }

    public static String secretShort() {
        return secret.length() <= 8 ? secret : secret.substring(0, 8);
    }

    public static File file() {
        return file;
    }

    private static String randomHex(int len) {
        byte[] b = new byte[len / 2];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) {
            sb.append(Character.forDigit((x >> 4) & 0xF, 16)).append(Character.forDigit(x & 0xF, 16));
        }
        return sb.toString();
    }
}
