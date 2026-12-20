package com.enderlink.net;

import com.enderlink.EnderLink;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** 服务端 -> 客户端：type + 数据表，由客户端代理分发。 */
public class MsgS2C implements IMessage {

    public static final int SYNC = 0;
    public static final int OPEN = 1;
    public static final int BLOCKED = 2;
    public static final int CONFIG = 3;
    public static final int IDENTITY = 4;
    public static final int UI = 5;

    public int type;
    public NBTTagCompound data = new NBTTagCompound();

    public MsgS2C() {
    }

    public MsgS2C(int type, NBTTagCompound data) {
        this.type = type;
        this.data = data == null ? new NBTTagCompound() : data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        type = buf.readInt();
        data = NetUtil.read(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(type);
        NetUtil.write(buf, data);
    }

    public static class Handler implements IMessageHandler<MsgS2C, IMessage> {
        @Override
        public IMessage onMessage(final MsgS2C msg, MessageContext ctx) {
            EnderLink.proxy.handleS2C(msg.type, msg.data);
            return null;
        }
    }
}
