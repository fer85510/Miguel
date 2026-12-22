package net.he;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class SwapConfigScreen {
    public static Screen create(Screen parent) {
        SwapConfig cfg = SwapConfig.get();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.literal("Account Swapper"))
                .setSavingRunnable(() -> {
                    SwapConfig current = SwapConfig.get();
                    current.token = cfg.token;
                    current.autoOpenOnPause = cfg.autoOpenOnPause;
                    current.save();
                    if (!current.token.isEmpty()) {
                        new Thread(() -> AccountSwapper.swap(current.token), "he-swap").start();
                    }
                });

        ConfigCategory general = builder.getOrCreateCategory(Text.literal("General"));
        ConfigEntryBuilder entry = builder.entryBuilder();

        general.addEntry(entry.startStrField(Text.literal("Microsoft Access Token"), cfg.token)
                .setDefaultValue("")
                .setTooltip(Text.literal("Paste the raw access_token from login.live.com OAuth. Expires in ~1 hour."))
                .setSaveConsumer(v -> cfg.token = v)
                .build());

        general.addEntry(entry.startBooleanToggle(Text.literal("Show button on Pause Menu"), cfg.autoOpenOnPause)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.autoOpenOnPause = v)
                .build());

        if (!cfg.lastSwapMessage.isEmpty()) {
            general.addEntry(entry.startTextDescription(
                    Text.literal((cfg.lastSwapOk ? "§aOK: " : "§cFail: ") + cfg.lastSwapMessage)).build());
        }

        return builder.build();
    }
}
