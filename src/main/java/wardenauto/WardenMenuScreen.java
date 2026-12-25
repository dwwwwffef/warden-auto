package wardenauto;

import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class WardenMenuScreen extends Screen {
    private enum Tab { MAIN, SUPPLY, STORAGE, ITEMS, TRAVEL }

    private Tab tab = Tab.MAIN;
    private int scroll = 0;

    private TextFieldWidget foodCountField;
    private TextFieldWidget potionCountField;
    private TextFieldWidget freeSlotsField;
    private TextFieldWidget pvpSecField;
    private TextFieldWidget homeField;
    private TextFieldWidget wardenField;

    public WardenMenuScreen() {
        super(Text.literal("Warden Auto"));
    }

    @Override
    protected void init() {
        clearChildren();
        int panelW = Math.min(380, this.width - 20);
        int panelH = Math.min(248, this.height - 20);
        int x = (this.width - panelW) / 2;
        int y = (this.height - panelH) / 2;

        String[] labels = {"Главное", "Припасы", "Склад", "Вещи", "Команды"};
        Tab[] tabs = {Tab.MAIN, Tab.SUPPLY, Tab.STORAGE, Tab.ITEMS, Tab.TRAVEL};
        int tabW = (panelW - 18) / 5;
        for (int i = 0; i < 5; i++) {
            final Tab target = tabs[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(labels[i]), b -> {
                tab = target;
                scroll = 0;
                init();
            }).dimensions(x + 6 + i * (tabW + 1), y + 24, tabW, 18).build());
        }

        AutoConfig cfg = AutoConfig.get();

        if (tab == Tab.MAIN) {
            int halfW = (panelW - 22) / 2;
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("Маршрут: " + (cfg.followTrails ? "ВКЛ" : "ВЫКЛ")),
                    b -> {
                        PathPlayer.setEnabled(client, !cfg.followTrails);
                        init();
                    }).dimensions(x + 8, y + 52, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                    Text.literal("Цикл: " + (cfg.loopPath ? "ВКЛ" : "ВЫКЛ")),
                    b -> {
                        cfg.loopPath = !cfg.loopPath;
                        AutoConfig.save();
                        init();
                    }).dimensions(x + 14 + halfW, y + 52, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Выгрузить на склад"), b -> {
                LogisticsAutomation.startStorageCycle(client, true);
                close();
            }).dimensions(x + 8, y + 78, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Взять припасы"), b -> {
                LogisticsAutomation.startSupplyCycle(client, true);
                close();
            }).dimensions(x + 14 + halfW, y + 78, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Домой (вне PvP)"), b -> {
                TravelSender.send(client, cfg.homeCommand, false);
                close();
            }).dimensions(x + 8, y + 104, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Стоп авто"), b -> {
                LogisticsAutomation.cancel(client);
                PathPlayer.setEnabled(client, false);
                init();
            }).dimensions(x + 14 + halfW, y + 104, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                    Text.literal("Автосклад: " + (cfg.autoStorageOnLowSlots ? "ВКЛ" : "ВЫКЛ")),
                    b -> {
                        cfg.autoStorageOnLowSlots = !cfg.autoStorageOnLowSlots;
                        AutoConfig.save();
                        init();
                    }).dimensions(x + 8, y + 130, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                    Text.literal("Автоеда/зелья: " + ((cfg.autoEat || cfg.autoPotion) ? "ВКЛ" : "ВЫКЛ")),
                    b -> {
                        boolean next = !(cfg.autoEat && cfg.autoPotion);
                        cfg.autoEat = next;
                        cfg.autoPotion = next;
                        AutoConfig.save();
                        init();
                    }).dimensions(x + 14 + halfW, y + 130, halfW, 20).build());
        } else if (tab == Tab.SUPPLY) {
            addDrawableChild(ButtonWidget.builder(Text.literal("+ Добавить сундук припасов (взгляд/открыть)"), b -> {
                ChestLinker.bindTargeted(client, ChestLinker.BindMode.SUPPLY);
                init();
            }).dimensions(x + 8, y + 50, panelW - 16, 20).build());

            drawChestList(x, y + 78, panelW, cfg.supplyChests, true);
        } else if (tab == Tab.STORAGE) {
            addDrawableChild(ButtonWidget.builder(Text.literal("+ Добавить сундук склада (взгляд/открыть)"), b -> {
                ChestLinker.bindTargeted(client, ChestLinker.BindMode.STORAGE);
                init();
            }).dimensions(x + 8, y + 50, panelW - 16, 20).build());

            drawChestList(x, y + 78, panelW, cfg.storageChests, false);
        } else if (tab == Tab.ITEMS) {
            int halfW = (panelW - 22) / 2;
            addDrawableChild(ButtonWidget.builder(Text.literal("Запомнить еду из руки"), b -> {
                HandItemPicker.rememberFoodFromHand(client);
                init();
            }).dimensions(x + 8, y + 52, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Запомнить зелье из руки"), b -> {
                HandItemPicker.rememberPotionFromHand(client);
                init();
            }).dimensions(x + 14 + halfW, y + 52, halfW, 20).build());

            foodCountField = new TextFieldWidget(this.textRenderer, x + 8, y + 114, halfW, 18, Text.literal("Еды"));
            foodCountField.setText(String.valueOf(cfg.targetFoodCount));
            addDrawableChild(foodCountField);

            potionCountField = new TextFieldWidget(this.textRenderer, x + 14 + halfW, y + 114, halfW, 18, Text.literal("Зелий"));
            potionCountField.setText(String.valueOf(cfg.targetPotionCount));
            addDrawableChild(potionCountField);

            freeSlotsField = new TextFieldWidget(this.textRenderer, x + 8, y + 158, halfW, 18, Text.literal("Слотов"));
            freeSlotsField.setText(String.valueOf(cfg.minFreeMainSlots));
            addDrawableChild(freeSlotsField);

            pvpSecField = new TextFieldWidget(this.textRenderer, x + 14 + halfW, y + 158, halfW, 18, Text.literal("PvP сек"));
            pvpSecField.setText(String.valueOf(cfg.pvpCooldownSeconds));
            addDrawableChild(pvpSecField);

            addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить лимиты"), b -> {
                cfg.targetFoodCount = parseInt(foodCountField.getText(), cfg.targetFoodCount, 0, 128);
                cfg.targetPotionCount = parseInt(potionCountField.getText(), cfg.targetPotionCount, 0, 36);
                cfg.minFreeMainSlots = parseInt(freeSlotsField.getText(), cfg.minFreeMainSlots, 1, 27);
                cfg.pvpCooldownSeconds = parseInt(pvpSecField.getText(), cfg.pvpCooldownSeconds, 1, 120);
                AutoConfig.save();
                init();
            }).dimensions(x + 8, y + 186, panelW - 16, 20).build());
        } else {
            homeField = new TextFieldWidget(this.textRenderer, x + 8, y + 66, panelW - 16, 20, Text.literal("Дом"));
            homeField.setMaxLength(128);
            homeField.setText(cfg.homeCommand);
            addDrawableChild(homeField);

            wardenField = new TextFieldWidget(this.textRenderer, x + 8, y + 114, panelW - 16, 20, Text.literal("Варден"));
            wardenField.setMaxLength(128);
            wardenField.setText(cfg.wardenCommand);
            addDrawableChild(wardenField);

            addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить команды"), b -> {
                cfg.homeCommand = homeField.getText().trim();
                cfg.wardenCommand = wardenField.getText().trim();
                AutoConfig.save();
            }).dimensions(x + 8, y + 144, panelW - 16, 20).build());

            int halfW = (panelW - 22) / 2;
            addDrawableChild(ButtonWidget.builder(Text.literal("Тест: Домой"), b -> {
                TravelSender.sendNow(client, homeField.getText().trim());
                close();
            }).dimensions(x + 8, y + 172, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Тест: Варден"), b -> {
                TravelSender.sendNow(client, wardenField.getText().trim());
                close();
            }).dimensions(x + 14 + halfW, y + 172, halfW, 20).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), b -> close())
                .dimensions(x + panelW - 76, y + panelH - 26, 68, 20).build());
    }

    private void drawChestList(int x, int listY, int panelW, List<String> list, boolean supply) {
        int maxRows = 5;
        for (int i = 0; i < maxRows; i++) {
            int idx = i + scroll;
            if (idx >= list.size()) break;
            String key = list.get(idx);
            int rowY = listY + i * 22;
            addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> {
                if (supply) ChestLinker.removeSupplyChest(key);
                else ChestLinker.removeStorageChest(key);
                init();
            }).dimensions(x + panelW - 34, rowY, 24, 18).build());
        }
        if (list.size() > maxRows) {
            addDrawableChild(ButtonWidget.builder(Text.literal("^"), b -> {
                scroll = Math.max(0, scroll - 1);
                init();
            }).dimensions(x + panelW - 60, listY, 20, 18).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("v"), b -> {
                scroll = Math.min(Math.max(0, list.size() - maxRows), scroll + 1);
                init();
            }).dimensions(x + panelW - 60, listY + (maxRows - 1) * 22, 20, 18).build());
        }
    }

    private int parseInt(String raw, int fallback, int min, int max) {
        try {
            int v = Integer.parseInt(raw.trim());
            return Math.max(min, Math.min(max, v));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int panelW = Math.min(380, this.width - 20);
        int panelH = Math.min(248, this.height - 20);
        int x = (this.width - panelW) / 2;
        int y = (this.height - panelH) / 2;

        context.fill(0, 0, this.width, this.height, 0x88000000);
        context.fill(x, y, x + panelW, y + panelH, 0xF218181B);
        context.fill(x, y, x + panelW, y + 1, 0xFF3F3F46);
        context.fill(x, y + panelH - 1, x + panelW, y + panelH, 0xFF3F3F46);
        context.fill(x, y + 1, x + 1, y + panelH - 1, 0xFF3F3F46);
        context.fill(x + panelW - 1, y + 1, x + panelW, y + panelH - 1, 0xFF3F3F46);
        context.fill(x, y, x + panelW, y + 20, 0xFF27272A);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Warden Auto v1.2.1"), x + 10, y + 6, 0xFFF4F4F5);

        AutoConfig cfg = AutoConfig.get();
        if (tab == Tab.MAIN) {
            int freeMain = ChestInventoryTransfer.countFreeMainInventorySlots(client);
            String pvpInfo = PvpGuard.isInPvp() ? ("PvP: " + PvpGuard.remainingSeconds() + "с") : "PvP: нет";
            int haveFood = ChestInventoryTransfer.countItemEverywhere(client, AutoConfig.extractId(cfg.foodKey));
            int havePot = ChestInventoryTransfer.countItemEverywhere(client, AutoConfig.extractId(cfg.potionKey));
            context.drawTextWithShadow(this.textRenderer,
                    Text.literal("Свободно в инвентаре: " + freeMain + " (лимит " + cfg.minFreeMainSlots + ") | " + pvpInfo),
                    x + 10, y + 158, 0xFFA1A1AA);
            context.drawTextWithShadow(this.textRenderer,
                    Text.literal("Еда: " + haveFood + "/" + cfg.targetFoodCount + " | Зелья: " + havePot + "/" + cfg.targetPotionCount),
                    x + 10, y + 171, 0xFFA1A1AA);
            context.drawTextWithShadow(this.textRenderer,
                    Text.literal("Статус: " + LogisticsAutomation.statusText()),
                    x + 10, y + 184, 0xFFE4E4E7);
        } else if (tab == Tab.SUPPLY || tab == Tab.STORAGE) {
            List<String> list = (tab == Tab.SUPPLY) ? cfg.supplyChests : cfg.storageChests;
            for (int i = 0; i < 5; i++) {
                int idx = i + scroll;
                if (idx >= list.size()) break;
                context.drawTextWithShadow(this.textRenderer,
                        Text.literal((idx + 1) + ". " + list.get(idx)),
                        x + 12, y + 83 + i * 22, 0xFFE4E4E7);
            }
        } else if (tab == Tab.ITEMS) {
            context.drawTextWithShadow(this.textRenderer,
                    Text.literal("Еда: " + AutoConfig.extractLabel(cfg.foodKey)), x + 10, y + 80, 0xFFE4E4E7);
            context.drawTextWithShadow(this.textRenderer,
                    Text.literal("Зелье: " + AutoConfig.extractLabel(cfg.potionKey)), x + 10, y + 92, 0xFFE4E4E7);
            context.drawTextWithShadow(this.textRenderer,
                    Text.literal("Сколько еды / зелий держать:"), x + 10, y + 104, 0xFFA1A1AA);
            context.drawTextWithShadow(this.textRenderer,
                    Text.literal("Мин. слотов инвентаря / PvP (сек):"), x + 10, y + 148, 0xFFA1A1AA);
        } else {
            context.drawTextWithShadow(this.textRenderer, Text.literal("Команда домой:"), x + 10, y + 54, 0xFFA1A1AA);
            context.drawTextWithShadow(this.textRenderer, Text.literal("Команда к вардену:"), x + 10, y + 102, 0xFFA1A1AA);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
