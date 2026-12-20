package com.enderlink.net;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.ByteBufOutputStream;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

/** NBT <-> ByteBuf 编解码，所有消息共用一个复合标签，减少样板代码。 */
public final class NetUtil {

    private NetUtil() {
    }

    public static void write(ByteBuf buf, NBTTagCompound tag) {
        try {
            ByteBufOutputStream out = new ByteBufOutputStream(buf);
            CompressedStreamTools.writeCompressed(tag, out);
            out.close();
        } catch (Exception e) {
            throw new RuntimeException("EnderLink 数据写入失败", e);
        }
    }

    public static NBTTagCompound read(ByteBuf buf) {
        try {
            ByteBufInputStream in = new ByteBufInputStream(buf);
            NBTTagCompound tag = CompressedStreamTools.readCompressed(in);
            in.close();
            return tag == null ? new NBTTagCompound() : tag;
        } catch (Exception e) {
            throw new RuntimeException("EnderLink 数据读取失败", e);
        }
    }
}
