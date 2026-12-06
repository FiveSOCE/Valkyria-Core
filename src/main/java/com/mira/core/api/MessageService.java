package com.mira.core.api;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;

public interface MessageService {
    /** Presentation only: never parse this value back into an economy transaction. */
    default String compactNumber(double value) {
        if (!Double.isFinite(value)) return Double.toString(value);
        var number = java.math.BigDecimal.valueOf(value);
        var magnitude = number.abs();
        String[] suffixes = {"", "K", "M", "B", "T"};
        int tier = 0;
        var thousand = java.math.BigDecimal.valueOf(1000);
        while (tier < suffixes.length - 1 && magnitude.compareTo(thousand) >= 0) {
            magnitude = magnitude.movePointLeft(3);
            number = number.movePointLeft(3);
            tier++;
        }
        var rounded = number.setScale(2, java.math.RoundingMode.HALF_UP);
        if (tier > 0 && tier < suffixes.length - 1 && rounded.abs().compareTo(thousand) >= 0) {
            rounded = number.movePointLeft(3).setScale(2, java.math.RoundingMode.HALF_UP);
            tier++;
        }
        return rounded.stripTrailingZeros().toPlainString() + suffixes[tier];
    }

    default String compactMoney(double value) {
        return value < 0 ? "-$" + compactNumber(-value) : "$" + compactNumber(value);
    }

    Component prefix();

    Component parse(String legacyText);

    void send(CommandSender recipient, Component message);

    default void send(CommandSender recipient, String legacyText) {
        send(recipient, parse(legacyText));
    }
}
