package com.enderlink.net;

import com.enderlink.ServerHandler;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** 客户端 -> 服务端：一个 action 字符串 + 参数表。 */
public class MsgC2S implements IMessage {

    public String action = "";
    public NBTTagCompound data = new NBTTagCompound();

    public MsgC2S() {
    }

    public MsgC2S(String action, NBTTagCompound data) {
        this.action = action;
        this.data = data == null ? new NBTTagCompound() : data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        action = ByteBufUtils.readUTF8String(buf);
        data = NetUtil.read(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, action);
        NetUtil.write(buf, data);
    }

    public static class Handler implements IMessageHandler<MsgC2S, IMessage> {
        @Override
        public IMessage onMessage(MsgC2S msg, MessageContext ctx) {
            if (ctx.getServerHandler() == null || ctx.getServerHandler().player == null) {
                return null;
            }
            final net.minecraft.entity.player.EntityPlayerMP player = ctx.getServerHandler().player;
            final String action = msg.action;
            final NBTTagCompound data = msg.data;
            player.mcServer.addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    ServerHandler.handle(player, action, data);
                }
            });
            return null;
        }
    }
}
