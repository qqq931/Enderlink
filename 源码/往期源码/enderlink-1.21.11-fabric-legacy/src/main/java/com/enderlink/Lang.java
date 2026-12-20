package com.enderlink;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/**
 * 统一的文案入口。所有界面、聊天、指令提示都走这里，文案放在
 * {@code assets/enderlink/lang/*.json}，客户端按自己的语言显示。
 */
public final class Lang {
	private Lang() {
	}

	public static MutableText t(String key) {
		return Text.translatable(key);
	}

	public static MutableText t(String key, Object... args) {
		return Text.translatable(key, args);
	}
}
