package com.madiig.dragoncurse.client.screen;

import com.madiig.dragoncurse.curse.LocalRole;
import com.madiig.dragoncurse.item.ModItems;
import com.madiig.dragoncurse.recipe.ExcaliburRecipe;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.*;

/** Книга Пам'яті — довідник крафтів у стилі JEI: пошук, список предметів, рецепти і використання. */
public class CurseBookScreen extends Screen {
    private static final int W = 340, H = 216;
    private static final int COLS = 8, ROWS = 9;

    /** Один показуваний рецепт: 9 клітинок (null = порожньо), результат, місце крафту. */
    private record View(Ingredient[] grid, ItemStack[] fixed, ItemStack result, boolean twoByTwo, String note) {}

    private final Map<Item, List<View>> byOutput = new LinkedHashMap<>();
    private final List<View> allViews = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();
    private List<Item> filtered = new ArrayList<>();
    private int page = 0;
    private Item selected = null;
    private boolean usageMode = false;
    private List<View> shown = List.of();
    private int recipeIdx = 0;

    private EditBox search;
    private int x0, y0;

    public CurseBookScreen() {
        super(Component.literal("Книга Пам'яті"));
    }

    @Override
    protected void init() {
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        buildData();

        search = new EditBox(font, x0 + 8, y0 + 8, COLS * 18, 14, Component.literal("Пошук"));
        search.setHint(Component.literal("Пошук...").withStyle(ChatFormatting.DARK_GRAY));
        search.setResponder(s -> refilter());
        addRenderableWidget(search);
        setInitialFocus(search);

        addRenderableWidget(Button.builder(Component.literal("<"), b -> { if (page > 0) page--; })
                .bounds(x0 + 8, y0 + H - 22, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { if (page < maxPage()) page++; })
                .bounds(x0 + 8 + COLS * 18 - 20, y0 + H - 22, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("<"), b -> { if (recipeIdx > 0) recipeIdx--; })
                .bounds(x0 + 178, y0 + 150, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { if (recipeIdx < shown.size() - 1) recipeIdx++; })
                .bounds(x0 + W - 28, y0 + 150, 20, 16).build());
        refilter();
    }

    private void buildData() {
        byOutput.clear();
        allViews.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        RegistryAccess ra = mc.level.registryAccess();
        for (CraftingRecipe r : mc.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            ItemStack out = r.getResultItem(ra);
            if (out.isEmpty()) continue;
            Ingredient[] grid = new Ingredient[9];
            boolean small;
            if (r instanceof ShapedRecipe s) {
                int w = s.getWidth(), h = s.getHeight();
                for (int yy = 0; yy < h; yy++)
                    for (int xx = 0; xx < w; xx++)
                        grid[yy * 3 + xx] = s.getIngredients().get(yy * w + xx);
                small = w <= 2 && h <= 2;
            } else if (r instanceof ShapelessRecipe s) {
                for (int i = 0; i < Math.min(9, s.getIngredients().size()); i++) grid[i] = s.getIngredients().get(i);
                small = s.getIngredients().size() <= 4;
            } else {
                continue;
            }
            add(new View(grid, null, out.copy(), small, null));
        }
        // особливі рецепти
        ItemStack[] bookGrid = new ItemStack[9];
        bookGrid[0] = new ItemStack(Items.BOOK);
        add(new View(null, bookGrid, new ItemStack(ModItems.CURSE_BOOK), true, "Тільки в сітці інвентаря (не у верстаті)"));
        if (LocalRole.excaliburUnlocked) {
            add(new View(null, ExcaliburRecipe.displayStacks(), new ItemStack(ModItems.EXCALIBUR), false,
                    "Книги мають бути V рівня"));
        }
        items.clear();
        items.addAll(byOutput.keySet());
        items.sort(Comparator.comparingInt(BuiltInRegistries.ITEM::getId));
        if (LocalRole.excaliburUnlocked) {
            items.remove(ModItems.EXCALIBUR);
            items.add(0, ModItems.EXCALIBUR);
        }
    }

    private void add(View v) {
        byOutput.computeIfAbsent(v.result().getItem(), k -> new ArrayList<>()).add(v);
        allViews.add(v);
    }

    private void refilter() {
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        filtered = new ArrayList<>();
        for (Item it : items) {
            if (q.isEmpty()) {
                filtered.add(it);
                continue;
            }
            String name = it.getDescription().getString().toLowerCase(Locale.ROOT);
            String id = BuiltInRegistries.ITEM.getKey(it).getPath();
            if (name.contains(q) || id.contains(q)) filtered.add(it);
        }
        page = Math.min(page, maxPage());
    }

    private int maxPage() {
        return Math.max(0, (filtered.size() - 1) / (COLS * ROWS));
    }

    public void selectForTest(Item item) {
        select(item, false);
    }

    private void select(Item item, boolean usages) {
        selected = item;
        usageMode = usages;
        recipeIdx = 0;
        if (!usages) {
            shown = byOutput.getOrDefault(item, List.of());
        } else {
            List<View> list = new ArrayList<>();
            for (View v : allViews) {
                boolean uses = false;
                if (v.grid() != null) {
                    for (Ingredient ing : v.grid()) {
                        if (ing == null || ing.isEmpty()) continue;
                        for (ItemStack s : ing.getItems()) if (s.is(item)) { uses = true; break; }
                        if (uses) break;
                    }
                } else if (v.fixed() != null) {
                    for (ItemStack s : v.fixed()) if (s != null && s.is(item)) { uses = true; break; }
                }
                if (uses) list.add(v);
            }
            shown = list;
        }
    }

    // ------------------------------------------------------------------ малювання

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, 0xFF2A1A0E);
        g.fill(x0, y0, x0 + W, y0 + H, 0xFFE8D9B5);
        g.fill(x0 + 164, y0 + 4, x0 + 165, y0 + H - 4, 0xFF8B6B45);

        ItemStack hover = ItemStack.EMPTY;

        // список предметів
        int start = page * COLS * ROWS;
        for (int i = 0; i < COLS * ROWS && start + i < filtered.size(); i++) {
            int sx = x0 + 8 + (i % COLS) * 18, sy = y0 + 26 + (i / COLS) * 18;
            Item it = filtered.get(start + i);
            boolean over = mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18;
            g.fill(sx, sy, sx + 17, sy + 17, it == selected ? 0xFFB08850 : (over ? 0xFFD4C094 : 0xFFDCCBA2));
            ItemStack st = new ItemStack(it);
            g.renderItem(st, sx, sy);
            if (over) hover = st;
        }
        g.drawCenteredString(font, (page + 1) + "/" + (maxPage() + 1), x0 + 8 + COLS * 9, y0 + H - 18, 0x5A4025);

        // права сторінка
        int rx = x0 + 174;
        if (selected == null) {
            drawLore(g, rx, y0 + 10);
        } else {
            g.drawString(font, Component.literal(usageMode ? "Де використовується:" : "Як зробити:"), rx, y0 + 10, 0x5A4025, false);
            g.drawString(font, new ItemStack(selected).getHoverName(), rx, y0 + 22, 0x2B1A0A, false);
            if (shown.isEmpty()) {
                g.drawString(font, Component.literal(usageMode ? "Ніде не використовується" : "Не крафтиться"), rx, y0 + 60, 0x8A2020, false);
            } else {
                recipeIdx = Math.min(recipeIdx, shown.size() - 1);
                View v = shown.get(recipeIdx);
                int gx = rx + 6, gy = y0 + 44;
                long tick = Util.getMillis() / 1000;
                for (int i = 0; i < 9; i++) {
                    int sx = gx + (i % 3) * 18, sy = gy + (i / 3) * 18;
                    g.fill(sx, sy, sx + 17, sy + 17, 0xFF8B8B8B);
                    g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFFC6C6C6);
                    ItemStack st = ItemStack.EMPTY;
                    if (v.grid() != null && v.grid()[i] != null && !v.grid()[i].isEmpty()) {
                        ItemStack[] opts = v.grid()[i].getItems();
                        if (opts.length > 0) st = opts[(int) (tick % opts.length)];
                    } else if (v.fixed() != null && v.fixed()[i] != null) {
                        st = v.fixed()[i];
                    }
                    if (!st.isEmpty()) {
                        g.renderItem(st, sx, sy);
                        if (mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) hover = st;
                    }
                }
                g.drawString(font, "→", gx + 60, gy + 22, 0x2B1A0A, false);
                int ox = gx + 78, oy = gy + 18;
                g.fill(ox - 4, oy - 4, ox + 21, oy + 21, 0xFF8B8B8B);
                g.fill(ox - 3, oy - 3, ox + 21, oy + 21, 0xFFC6C6C6);
                g.renderItem(v.result(), ox, oy);
                g.renderItemDecorations(font, v.result(), ox, oy);
                if (mx >= ox && mx < ox + 18 && my >= oy && my < oy + 18) hover = v.result();

                String where = v.twoByTwo() ? "Інвентар 2×2 — може будь-хто" : "Верстат — лише Сліпий";
                g.drawString(font, where, rx, y0 + 108, v.twoByTwo() ? 0x2E6B2E : 0x7A2E7A, false);
                if (v.note() != null) {
                    List<FormattedCharSequence> lines = font.split(Component.literal(v.note()), W - 184);
                    for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), rx, y0 + 120 + i * 10, 0x8A2020, false);
                }
                g.drawCenteredString(font, "Рецепт " + (recipeIdx + 1) + "/" + shown.size(), rx + 78, y0 + 154, 0x5A4025);
            }
        }
        g.drawString(font, "ЛКМ — крафт, ПКМ — де використовується", rx, y0 + H - 14, 0x8B6B45, false);

        super.render(g, mx, my, pt);
        if (!hover.isEmpty()) g.renderTooltip(font, hover, mx, my);
    }

    private void drawLore(GuiGraphics g, int x, int y) {
        String lore = "Ви пішли на Дракона без Екскалібура і програли. Дракон прокляв вас: один осліп, " +
                "другий оглух, а ти онімів. Пам'ять стерто всім, крім тебе — лише ти пам'ятаєш, як щось крафтити.\n\n" +
                "Покажи Сліпому, що крафтити, мітками [G]. Креслення Екскалібура сховане у Пекельній фортеці: " +
                "шукай драбину в центрі перехрестя мостів. Залу стереже Мега Іфрит.";
        List<FormattedCharSequence> lines = font.split(Component.literal(lore), W - 184);
        g.drawString(font, Component.literal("Книга Пам'яті").withStyle(ChatFormatting.BOLD), x, y, 0x3A1A5A, false);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x, y + 16 + i * 10, 0x2B1A0A, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int start = page * COLS * ROWS;
        for (int i = 0; i < COLS * ROWS && start + i < filtered.size(); i++) {
            int sx = x0 + 8 + (i % COLS) * 18, sy = y0 + 26 + (i / COLS) * 18;
            if (mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) {
                select(filtered.get(start + i), button == 1);
                return true;
            }
        }
        // клік по інгредієнту в рецепті — перейти до нього
        if (selected != null && !shown.isEmpty()) {
            View v = shown.get(Math.min(recipeIdx, shown.size() - 1));
            int gx = x0 + 180, gy = y0 + 44;
            long tick = Util.getMillis() / 1000;
            for (int i = 0; i < 9; i++) {
                int sx = gx + (i % 3) * 18, sy = gy + (i / 3) * 18;
                if (mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) {
                    ItemStack st = ItemStack.EMPTY;
                    if (v.grid() != null && v.grid()[i] != null && !v.grid()[i].isEmpty()) {
                        ItemStack[] opts = v.grid()[i].getItems();
                        if (opts.length > 0) st = opts[(int) (tick % opts.length)];
                    } else if (v.fixed() != null && v.fixed()[i] != null) st = v.fixed()[i];
                    if (!st.isEmpty()) {
                        select(st.getItem(), button == 1);
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx < x0 + 164) {
            if (delta < 0 && page < maxPage()) page++;
            else if (delta > 0 && page > 0) page--;
        } else if (!shown.isEmpty()) {
            if (delta < 0 && recipeIdx < shown.size() - 1) recipeIdx++;
            else if (delta > 0 && recipeIdx > 0) recipeIdx--;
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
