package wardenauto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class WardenMenuScreen extends Screen {
    private enum Tab { CHESTS, TRAVEL, AUTO }

    private Tab tab = Tab.CHESTS;
    private TextFieldWidget homeField;
    private TextFieldWidget wardenField;
    private TextFieldWidget foodField;
    private TextFieldWidget potionField;
    private int storageScroll = 0;

    public WardenMenuScreen() {
        super(Text.literal("Warden Auto"));
    }

    @Override
    protected void init() {
        clearChildren();
        int panelW = Math.min(360, this.width - 24);
        int panelH = Math.min(236, this.height - 24);
        int x = (this.width - panelW) / 2;
        int y = (this.height - panelH) / 2;

        int tabW = (panelW - 16) / 3;
        addDrawableChild(ButtonWidget.builder(Text.literal("Сундуки"), b -> switchTab(Tab.CHESTS))
                .dimensions(x + 6, y + 24, tabW, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Команды"), b -> switchTab(Tab.TRAVEL))
                .dimensions(x + 8 + tabW, y + 24, tabW, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Авто"), b -> switchTab(Tab.AUTO))
                .dimensions(x + 10 + tabW * 2, y + 24, tabW, 20).build());

        AutoConfig cfg = AutoConfig.get();

        if (tab == Tab.CHESTS) {
            int halfW = (panelW - 18) / 2;
            addDrawableChild(ButtonWidget.builder(Text.literal("+ Запасы (взгляд)"), b -> {
                ChestLinker.bindTargeted(client, ChestLinker.BindMode.SUPPLY);
                init();
            }).dimensions(x + 8, y + 54, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Снять запасы"), b -> {
                ChestLinker.clearSupplyChest();
                init();
            }).dimensions(x + 12 + halfW, y + 54, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("+ Склад (взгляд)"), b -> {
                ChestLinker.bindTargeted(client, ChestLinker.BindMode.STORAGE);
                init();
            }).dimensions(x + 8, y + 78, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Идти к запасам"), b -> {
                BlockPos pos = ChestLinker.parsePos(cfg.supplyChest);
                ChestNavigator.startApproach(client, pos, ChestInventoryTransfer.Mode.SUPPLY);
                close();
            }).dimensions(x + 12 + halfW, y + 78, halfW, 20).build());

            List<String> storages = new ArrayList<>(cfg.storageChests);
            int maxRows = 4;
            int listY = y + 116;
            for (int i = 0; i < maxRows; i++) {
                int idx = i + storageScroll;
                if (idx >= storages.size()) {
                    break;
                }
                String key = storages.get(idx);
                int rowY = listY + i * 22;
                addDrawableChild(ButtonWidget.builder(Text.literal("Идти"), b -> {
                    BlockPos pos = ChestLinker.parsePos(key);
                    ChestNavigator.startApproach(client, pos, ChestInventoryTransfer.Mode.STORAGE);
                    close();
                }).dimensions(x + panelW - 102, rowY, 44, 18).build());

                addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> {
                    ChestLinker.removeStorageChest(key);
                    init();
                }).dimensions(x + panelW - 54, rowY, 24, 18).build());
            }

            if (storages.size() > maxRows) {
                addDrawableChild(ButtonWidget.builder(Text.literal("^"), b -> {
                    storageScroll = Math.max(0, storageScroll - 1);
                    init();
                }).dimensions(x + panelW - 26, listY, 18, 18).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("v"), b -> {
                    storageScroll = Math.min(Math.max(0, storages.size() - maxRows), storageScroll + 1);
                    init();
                }).dimensions(x + panelW - 26, listY + (maxRows - 1) * 22, 18, 18).build());
            }
        } else if (tab == Tab.TRAVEL) {
            homeField = new TextFieldWidget(this.textRenderer, x + 10, y + 66, panelW - 20, 20, Text.literal("Дом"));
            homeField.setMaxLength(128);
            homeField.setText(cfg.homeCommand);
            addDrawableChild(homeField);

            wardenField = new TextFieldWidget(this.textRenderer, x + 10, y + 114, panelW - 20, 20, Text.literal("Варден"));
            wardenField.setMaxLength(128);
            wardenField.setText(cfg.wardenCommand);
            addDrawableChild(wardenField);

            addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить команды"), b -> {
                cfg.homeCommand = homeField.getText().trim();
                cfg.wardenCommand = wardenField.getText().trim();
                AutoConfig.save();
                if (client != null && client.player != null) {
                    client.player.sendMessage(Text.literal("[WardenAuto] Команды сохранены"), true);
                }
            }).dimensions(x + 10, y + 144, panelW - 20, 20).build());

            int halfW = (panelW - 26) / 2;
            addDrawableChild(ButtonWidget.builder(Text.literal("Тест: Домой"), b -> {
                TravelSender.send(client, homeField.getText().trim());
                close();
            }).dimensions(x + 10, y + 172, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Тест: Варден"), b -> {
                TravelSender.send(client, wardenField.getText().trim());
                close();
            }).dimensions(x + 16 + halfW, y + 172, halfW, 20).build());
        } else {
            foodField = new TextFieldWidget(this.textRenderer, x + 10, y + 66, panelW - 20, 20, Text.literal("Еда"));
            foodField.setMaxLength(128);
            foodField.setText(cfg.foodItemId);
            addDrawableChild(foodField);

            potionField = new TextFieldWidget(this.textRenderer, x + 10, y + 110, panelW - 20, 20, Text.literal("Зелье"));
            potionField.setMaxLength(128);
            potionField.setText(cfg.potionItemId);
            addDrawableChild(potionField);

            addDrawableChild(ButtonWidget.builder(Text.literal("Автоеда: " + (cfg.autoEat ? "ВКЛ" : "ВЫКЛ")), b -> {
                cfg.autoEat = !cfg.autoEat;
                AutoConfig.save();
                init();
            }).dimensions(x + 10, y + 140, (panelW - 26) / 2, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Автозелье: " + (cfg.autoPotion ? "ВКЛ" : "ВЫКЛ")), b -> {
                cfg.autoPotion = !cfg.autoPotion;
                AutoConfig.save();
                init();
            }).dimensions(x + 16 + (panelW - 26) / 2, y + 140, (panelW - 26) / 2, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить предметы"), b -> {
                cfg.foodItemId = foodField.getText().trim();
                cfg.potionItemId = potionField.getText().trim();
                AutoConfig.save();
            }).dimensions(x + 10, y + 168, panelW - 20, 20).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), b -> close())
                .dimensions(x + panelW - 76, y + panelH - 26, 68, 20).build());
    }

    private void switchTab(Tab next) {
        this.tab = next;
        this.storageScroll = 0;
        init();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int panelW = Math.min(360, this.width - 24);
        int panelH = Math.min(236, this.height - 24);
        int x = (this.width - panelW) / 2;
        int y = (this.height - panelH) / 2;

        // Тёмная карточка в стиле современного AI/панельного UI (как у Claude)
        context.fill(0, 0, this.width, this.height, 0x88000000);
        context.fill(x, y, x + panelW, y + panelH, 0xF218181B);
        context.fill(x, y, x + panelW, y + 1, 0xFF3F3F46);
        context.fill(x, y + panelH - 1, x + panelW, y + panelH, 0xFF3F3F46);
        context.fill(x, y + 1, x + 1, y + panelH - 1, 0xFF3F3F46);
        context.fill(x + panelW - 1, y + 1, x + panelW, y + panelH - 1, 0xFF3F3F46);
        context.fill(x, y, x + panelW, y + 20, 0xFF27272A);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Warden Auto  •  Панель управления"), x + 10, y + 6, 0xFFF4F4F5);

        AutoConfig cfg = AutoConfig.get();
        if (tab == Tab.CHESTS) {
            String supplyText = cfg.supplyChest.isBlank() ? "не задан" : cfg.supplyChest;
            context.drawTextWithShadow(this.textRenderer, Text.literal("Запасы: " + supplyText), x + 10, y + 102, 0xFFA1A1AA);
            List<String> storages = cfg.storageChests;
            int maxRows = 4;
            for (int i = 0; i < maxRows; i++) {
                int idx = i + storageScroll;
                if (idx >= storages.size()) {
                    break;
                }
                context.drawTextWithShadow(this.textRenderer,
                        Text.literal((idx + 1) + ". " + storages.get(idx)),
                        x + 12, y + 121 + i * 22, 0xFFE4E4E7);
            }
        } else if (tab == Tab.TRAVEL) {
            context.drawTextWithShadow(this.textRenderer, Text.literal("Команда домой:"), x + 10, y + 54, 0xFFA1A1AA);
            context.drawTextWithShadow(this.textRenderer, Text.literal("Команда к вардену:"), x + 10, y + 102, 0xFFA1A1AA);
        } else {
            context.drawTextWithShadow(this.textRenderer, Text.literal("ID еды (слот 1):"), x + 10, y + 54, 0xFFA1A1AA);
            context.drawTextWithShadow(this.textRenderer, Text.literal("ID зелья (слот 2):"), x + 10, y + 98, 0xFFA1A1AA);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
