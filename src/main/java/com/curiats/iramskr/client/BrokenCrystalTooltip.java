package com.curiats.iramskr.client;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.util.ItemTooltips;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class BrokenCrystalTooltip {
    private static final int MAX_WIDTH = 190;
    private static final int MIN_FRAGMENT_LENGTH = 1;
    private static final int MAX_FRAGMENT_LENGTH = 6;
    private static final int DESCRIPTION_LINE_COUNT = 3;
    private static final int DETAIL_LINE_COUNT = 5;
    private static final int COLOR_DESCRIPTION = 0xAAAAAA;
    private static final int COLOR_HINT = 0x555555;
    private static final ResourceLocation GLYPH_FONT = IramskrMod.id("arir");
    private static final Component BLANK_GLYPHS = Component.literal("??")
            .withStyle(style -> style.withFont(GLYPH_FONT));

    private static volatile List<int[]> runs;
    private static volatile List<List<int[]>> fragmentPools = List.of();
    private static volatile boolean customTooltipAvailable;

    public static void setCustomTooltipAvailable(boolean available) {
        customTooltipAvailable = available;
    }

    public static boolean isCustomTooltipAvailable() {
        return customTooltipAvailable;
    }

    public static void reload(ResourceManager resourceManager) {
        List<int[]> parsedRuns = List.of();
        try {
            Optional<Resource> resource = resourceManager.getResource(IramskrMod.id("renaacaer"));
            if (resource.isPresent()) {
                try (InputStream input = resource.get().open()) {
                    parsedRuns = parse(new String(input.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        } catch (Throwable ignored) {
        }
        fragmentPools = buildFragmentPools(parsedRuns);
        runs = parsedRuns;
    }

    private static List<List<int[]>> buildFragmentPools(List<int[]> runs) {
        List<List<int[]>> pools = new ArrayList<>(MAX_FRAGMENT_LENGTH + 1);
        pools.add(List.of());
        for (int length = MIN_FRAGMENT_LENGTH; length <= MAX_FRAGMENT_LENGTH; length++) {
            List<int[]> pool = new ArrayList<>();
            for (int[] run : runs) {
                if (run.length >= length) {
                    pool.add(run);
                }
            }
            pools.add(List.copyOf(pool));
        }
        return List.copyOf(pools);
    }

    private static List<int[]> ensureLoaded() {
        List<int[]> value = runs;
        if (value != null) {
            return value;
        }
        reload(Minecraft.getInstance().getResourceManager());
        value = runs;
        return value == null ? List.of() : value;
    }

    private static List<int[]> parse(String text) {
        List<int[]> result = new ArrayList<>();
        int[] buffer = new int[Math.max(1, text.codePointCount(0, text.length()))];
        int length = 0;
        for (int index = 0; index < text.length(); ) {
            int codePoint = text.codePointAt(index);
            index += Character.charCount(codePoint);
            if (visible(codePoint)) {
                buffer[length++] = codePoint;
            } else if (length > 0) {
                result.add(Arrays.copyOf(buffer, length));
                length = 0;
            }
        }
        if (length > 0) {
            result.add(Arrays.copyOf(buffer, length));
        }
        return result;
    }

    private static boolean visible(int codePoint) {
        // Resource packs can map non-ASCII codepoints to custom font glyphs.
        return codePoint == '?' || (codePoint < 128 && Character.isLetterOrDigit(codePoint));
    }

    private static boolean isObfuscated(int codePoint, boolean inverted) {
        if (inverted) {
            return codePoint != '?' && !Character.isWhitespace(codePoint);
        }
        return codePoint == '?';
    }

    private static int randomFragmentLength() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return MIN_FRAGMENT_LENGTH
                + random.nextInt(MAX_FRAGMENT_LENGTH - MIN_FRAGMENT_LENGTH + 1);
    }

    private static String fragment(List<int[]> fragments) {
        return fragment(fragments, randomFragmentLength());
    }

    private static String fragment(List<int[]> fragments, int length) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<List<int[]>> pools = fragmentPools;
        List<int[]> candidates = length < pools.size() ? pools.get(length) : List.of();
        if (!candidates.isEmpty()) {
            int[] run = candidates.get(random.nextInt(candidates.size()));
            int start = random.nextInt(run.length - length + 1);
            return new String(run, start, length);
        }
        if (fragments.isEmpty()) {
            return "?".repeat(length);
        }
        StringBuilder sampled = new StringBuilder(length);
        while (sampled.length() < length) {
            int[] run = fragments.get(random.nextInt(fragments.size()));
            sampled.appendCodePoint(run[random.nextInt(run.length)]);
        }
        return sampled.toString();
    }

    private static String resolveObfuscation(String template, List<int[]> fragments) {
        StringBuilder result = new StringBuilder(template.length());
        int lineStart = 0;
        while (true) {
            int newline = template.indexOf('\n', lineStart);
            int lineEnd = newline < 0 ? template.length() : newline;
            result.append(resolveLine(template.substring(lineStart, lineEnd), fragments));
            if (newline < 0) {
                break;
            }
            result.append('\n');
            lineStart = newline + 1;
        }
        return result.toString();
    }

    private static String resolveLine(String line, List<int[]> fragments) {
        int[] cells = line.codePoints().toArray();
        if (cells.length == 0) {
            return line;
        }
        List<Integer> markers = new ArrayList<>();
        for (int index = 0; index < cells.length; index++) {
            if (cells[index] == '?') {
                markers.add(index);
            }
        }
        if (markers.isEmpty()) {
            return line;
        }
        for (int marker : markers) {
            int length = Math.min(randomFragmentLength(), cells.length);
            int left = (length - 1) / 2;
            int start = Math.max(0, Math.min(marker - left, cells.length - length));
            String sampled = fragment(fragments, length);
            int cell = start;
            for (int index = 0; index < sampled.length() && cell < start + length; ) {
                int codePoint = sampled.codePointAt(index);
                index += Character.charCount(codePoint);
                cells[cell++] = codePoint;
            }
        }
        return new String(cells, 0, cells.length);
    }

    private record Piece(String text, boolean blank) {
    }

    private static List<Piece> linePieces(String template, List<int[]> fragments, boolean inverted) {
        if (inverted) {
            return invertedPieces(template, fragments);
        }
        return resolvedPieces(resolveObfuscation(template, fragments));
    }

    private static List<Piece> resolvedPieces(String text) {
        List<Piece> pieces = new ArrayList<>();
        for (int index = 0; index < text.length(); ) {
            if (text.startsWith("??", index)) {
                pieces.add(new Piece("??", true));
                index += 2;
                continue;
            }
            int codePoint = text.codePointAt(index);
            int length = Character.charCount(codePoint);
            pieces.add(new Piece(text.substring(index, index + length), false));
            index += length;
        }
        return pieces;
    }

    private static List<Piece> invertedPieces(String template, List<int[]> fragments) {
        List<Piece> pieces = new ArrayList<>();
        for (int index = 0; index < template.length(); ) {
            int codePoint = template.codePointAt(index);
            int length = Character.charCount(codePoint);
            if (isObfuscated(codePoint, true)) {
                appendSampledPieces(pieces, fragment(fragments));
            } else {
                pieces.add(new Piece(template.substring(index, index + length), false));
            }
            index += length;
        }
        return pieces;
    }

    private static void appendSampledPieces(List<Piece> pieces, String sampled) {
        for (int index = 0; index < sampled.length(); ) {
            if (sampled.startsWith("??", index)) {
                pieces.add(new Piece("??", true));
                index += 2;
                continue;
            }
            int codePoint = sampled.codePointAt(index);
            int length = Character.charCount(codePoint);
            pieces.add(new Piece(sampled.substring(index, index + length), false));
            index += length;
        }
    }

    private static Component fallbackLine(String template, List<int[]> fragments, ChatFormatting color) {
        MutableComponent result = Component.empty();
        StringBuilder plain = new StringBuilder();
        boolean inverted = BrokenCrystalClientEffect.inverted();
        for (Piece piece : linePieces(template, fragments, inverted)) {
            if (piece.blank()) {
                flushPlain(result, plain, color);
                result.append(Component.literal(piece.text())
                        .withStyle(style -> style.withColor(color).withFont(GLYPH_FONT)));
            } else {
                plain.append(piece.text());
            }
        }
        flushPlain(result, plain, color);
        return result;
    }

    private static void flushPlain(MutableComponent target, StringBuilder plain, ChatFormatting color) {
        if (plain.length() > 0) {
            target.append(Component.literal(plain.toString()).withStyle(color));
            plain.setLength(0);
        }
    }

    private static String text(String key) {
        // I18n.get runs String.format, so a literal '%' in display text would become "Format error: ...".
        return Component.translatable(key).getString();
    }

    public static Component nameLine() {
        return fallbackLine(text("tooltip.iramskr.broken_crystal.name"),
                ensureLoaded(), ChatFormatting.DARK_PURPLE);
    }

    public static void applyTextFallback(List<Component> tooltip) {
        List<int[]> fragments = ensureLoaded();
        tooltip.clear();
        tooltip.add(nameLine());
        if (ItemTooltips.isShiftDown()) {
            for (int index = 0; index < DETAIL_LINE_COUNT; index++) {
                tooltip.add(fallbackLine(text("tooltip.iramskr.broken_crystal.detail." + index),
                        fragments, ChatFormatting.GRAY));
            }
        } else {
            tooltip.add(fallbackLine(text("tooltip.iramskr.broken_crystal.description"),
                    fragments, ChatFormatting.GRAY));
            for (int index = 0; index < DESCRIPTION_LINE_COUNT; index++) {
                tooltip.add(fallbackLine(text("tooltip.iramskr.broken_crystal.description." + index),
                        fragments, ChatFormatting.GRAY));
            }
            tooltip.add(Component.empty());
            tooltip.add(fallbackLine(text(ItemTooltips.SHIFT_HINT),
                    fragments, ChatFormatting.DARK_GRAY));
        }
    }

    private interface Part {
        int width();

        int height();
    }

    private record TextPart(String text, int width) implements Part {
        @Override
        public int height() {
            return 0;
        }
    }

    private record GlyphPart(Component text, int width) implements Part {
        @Override
        public int height() {
            return 0;
        }
    }

    private record Row(List<Part> parts, int width, int height, int color) {
    }

    private static final class Layout {
        private final Font font;
        private final List<int[]> fragments;
        private final boolean inverted;
        private final int blankWidth;
        private final List<Row> rows = new ArrayList<>();
        private final List<Part> current = new ArrayList<>();
        private int currentWidth;
        private int currentHeight;
        private int currentColor;
        private int width;
        private int height;

        private Layout(Font font) {
            this.font = font;
            this.fragments = ensureLoaded();
            this.inverted = BrokenCrystalClientEffect.inverted();
            this.blankWidth = font.width(BLANK_GLYPHS);
            this.currentHeight = font.lineHeight;
        }

        private void addLine(String text, int color) {
            currentColor = color;
            for (Piece piece : linePieces(text, fragments, inverted)) {
                if (piece.blank()) {
                    addPart(new GlyphPart(BLANK_GLYPHS, blankWidth));
                } else if (piece.text().equals("\n")) {
                    flush();
                } else {
                    addPart(new TextPart(piece.text(), font.width(piece.text())));
                }
            }
            flush();
        }

        private void addBlank() {
            flush();
            rows.add(new Row(List.of(), 0, font.lineHeight, 0));
            height += font.lineHeight;
        }

        private void flush() {
            if (current.isEmpty()) {
                return;
            }
            rows.add(new Row(List.copyOf(current), currentWidth, currentHeight, currentColor));
            width = Math.max(width, currentWidth);
            height += currentHeight;
            current.clear();
            currentWidth = 0;
            currentHeight = font.lineHeight;
        }

        private void addPart(Part part) {
            if (!current.isEmpty() && currentWidth + part.width() > MAX_WIDTH) {
                flush();
            }
            current.add(part);
            currentWidth += part.width();
            currentHeight = Math.max(currentHeight, part.height());
        }

    }

    public static final class Renderer implements ClientTooltipComponent {
        private final List<Row> rows;
        private final int width;
        private final int height;

        public Renderer(Font font) {
            Layout layout = new Layout(font);
            if (ItemTooltips.isShiftDown()) {
                for (int index = 0; index < DETAIL_LINE_COUNT; index++) {
                    layout.addLine(text("tooltip.iramskr.broken_crystal.detail." + index),
                            COLOR_DESCRIPTION);
                }
            } else {
                layout.addLine(text("tooltip.iramskr.broken_crystal.description"), COLOR_DESCRIPTION);
                for (int index = 0; index < DESCRIPTION_LINE_COUNT; index++) {
                    layout.addLine(text("tooltip.iramskr.broken_crystal.description." + index),
                            COLOR_DESCRIPTION);
                }
                layout.addBlank();
                layout.addLine(text(ItemTooltips.SHIFT_HINT), COLOR_HINT);
            }
            this.rows = layout.rows;
            this.width = layout.width;
            this.height = layout.height;
        }

        @Override
        public int getWidth(Font font) {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            for (Row row : rows) {
                int cursor = x;
                for (Part part : row.parts()) {
                    if (part instanceof TextPart text) {
                        graphics.drawString(font, text.text(), cursor, y, row.color(), true);
                        cursor += text.width();
                    } else if (part instanceof GlyphPart glyph) {
                        graphics.drawString(font, glyph.text(), cursor, y, row.color(), true);
                        cursor += glyph.width();
                    }
                }
                y += row.height();
            }
        }
    }

    private BrokenCrystalTooltip() {
    }
}
