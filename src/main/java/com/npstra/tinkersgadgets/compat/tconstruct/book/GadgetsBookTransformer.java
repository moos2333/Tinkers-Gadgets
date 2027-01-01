package com.npstra.tinkersgadgets.compat.tconstruct.book;

import com.google.common.collect.Lists;
import com.npstra.tinkersgadgets.TinkersGadgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import slimeknights.mantle.client.book.BookTransformer;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.book.data.PageData;
import slimeknights.mantle.client.book.data.SectionData;
import slimeknights.mantle.client.book.data.content.ContentText;
import slimeknights.mantle.client.book.data.content.PageContent;
import slimeknights.mantle.client.book.data.element.ImageData;
import slimeknights.mantle.client.book.data.element.TextData;
import slimeknights.mantle.client.gui.book.element.ElementImage;
import slimeknights.mantle.client.gui.book.element.ElementItem;
import slimeknights.mantle.client.gui.book.element.SizedBookElement;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.book.content.ContentListing;
import slimeknights.tconstruct.library.book.content.ContentModifier;
import slimeknights.tconstruct.library.book.content.ContentPageIconList;
import slimeknights.tconstruct.library.book.content.ContentSingleStatMultMaterial;
import slimeknights.tconstruct.library.book.content.ContentTool;
import slimeknights.tconstruct.library.materials.IMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.IToolPart;
import slimeknights.tconstruct.library.tools.ToolCore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@SideOnly(Side.CLIENT)
public class GadgetsBookTransformer extends BookTransformer {

    private static final String PKG = "com.npstra.tinkersgadgets.compat.tconstruct";
    private static final int DETAIL_LINES_PER_PAGE = 15;
    private static final int DETAIL_MAX_LINE_WIDTH = 158;
    private static final int OVERVIEW_MAX_LINE_WIDTH = 164;
    private static final String NO_LINE_START_CHARS = "，。、；：？！）》”’」』】+,.;:!?)]}";

    private static final String LINE_BREAK = "\\\\n|\\r?\\n";

    private static final List<String> PART_STAT_ORDER = Arrays.asList(
            "connector", "grip", "fuel_tank", "heat_ray_emitter", "chain", "gun_barrel");

    @Override
    public void transform(BookData book) {
        buildTools(book);
        buildModifiers(book);
        buildMaterials(book);
    }

    private void buildTools(BookData book) {
        SectionData section = findSection(book, "tools");
        if (section == null) {
            return;
        }

        List<ToolCore> tools = TinkerRegistry.getTools().stream()
                .filter(GadgetsBookTransformer::isOurs)
                .sorted(Comparator.comparing(ToolCore::getIdentifier))
                .collect(Collectors.toList());
        if (tools.isEmpty()) {
            return;
        }

        ContentListing listing = new ContentListing();
        listing.title = book.translate("tools");
        addPage(section, "tools_index", listing);

        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        for (ToolCore tool : tools) {
            String baseKey = "tools." + tool.getIdentifier();
            List<String> paragraphs = splitParagraphs(book.strings.get(baseKey + ".text"));
            List<String> summaryParagraphs = splitParagraphs(book.strings.get(baseKey + ".summary"));

            ContentTool content = new ContentTool(tool);
            content.text = buildOverviewText(summaryParagraphs, paragraphs, font);
            content.properties = partProperties(tool);

            PageData page = addPage(section, tool.getIdentifier(), content);
            listing.addEntry(tool.getLocalizedName(), page);

            List<String[]> detailPages = paginateDetails(paragraphs);
            int detailIndex = 0;
            for (String[] pageLines : detailPages) {
                ContentText detail = new ContentText();
                detail.title = tool.getLocalizedName();
                detail.text = toTextData(pageLines);
                addPage(section, tool.getIdentifier() + "_details_" + detailIndex++, detail);
            }
        }
    }

    private static List<String> splitParagraphs(String raw) {
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        for (String line : raw.split(LINE_BREAK)) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private static TextData[] buildOverviewText(List<String> summaryParagraphs, List<String> fullParagraphs, FontRenderer font) {
        List<String> source = summaryParagraphs.isEmpty()
                ? (fullParagraphs.isEmpty() ? java.util.Collections.<String>emptyList() : fullParagraphs.subList(0, 1))
                : summaryParagraphs;
        List<TextData> result = new ArrayList<>();
        for (String paragraph : source) {
            List<String> wrapped = new ArrayList<>();
            wrapParagraph(paragraph, font, OVERVIEW_MAX_LINE_WIDTH, wrapped);
            for (String line : wrapped) {
                if (!result.isEmpty()) {
                    result.add(new TextData("\n"));
                }
                result.add(new TextData(line));
            }
        }
        return result.toArray(new TextData[0]);
    }

    private static List<String[]> paginateDetails(List<String> paragraphs) {
        List<String> lines = new ArrayList<>();
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        for (String paragraph : paragraphs) {
            wrapParagraph(paragraph, font, DETAIL_MAX_LINE_WIDTH, lines);
        }

        List<String[]> pages = new ArrayList<>();
        for (int i = 0; i < lines.size(); i += DETAIL_LINES_PER_PAGE) {
            int end = Math.min(lines.size(), i + DETAIL_LINES_PER_PAGE);
            String[] page = new String[end - i];
            for (int j = i; j < end; j++) {
                page[j - i] = lines.get(j);
            }
            pages.add(page);
        }
        return pages;
    }

    private static void wrapParagraph(String text, FontRenderer font, int maxWidth, List<String> out) {
        StringBuilder line = new StringBuilder();
        int lineWidth = 0;
        int i = 0;
        while (i < text.length()) {
            int start = i;
            char c = text.charAt(i);
            boolean spaceToken = Character.isWhitespace(c);
            if (spaceToken) {
                while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
                    i++;
                }
            } else if (c < 128) {
                while (i < text.length() && text.charAt(i) < 128 && !Character.isWhitespace(text.charAt(i))) {
                    i++;
                }
            } else {
                i++;
            }
            String token = text.substring(start, i);
            int width = font.getStringWidth(token);
            if (line.length() > 0 && lineWidth + width > maxWidth && !isNoLineStart(token)) {
                out.add(line.toString().trim());
                line.setLength(0);
                lineWidth = 0;
                if (!spaceToken) {
                    line.append(token);
                    lineWidth = width;
                }
            } else if (!spaceToken || line.length() > 0) {
                line.append(token);
                lineWidth += width;
            }
        }
        String tail = line.toString().trim();
        if (!tail.isEmpty()) {
            out.add(tail);
        }
    }

    private static boolean isNoLineStart(String token) {
        return token.length() == 1 && NO_LINE_START_CHARS.indexOf(token.charAt(0)) >= 0;
    }

    private static TextData[] toTextData(String[] lines) {
        List<TextData> result = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                result.add(new TextData("\n"));
            }
            result.add(new TextData(lines[i]));
        }
        return result.toArray(new TextData[0]);
    }

    private String[] partProperties(ToolCore tool) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (PartMaterialType component : tool.getToolBuildComponents()) {
            Set<IToolPart> parts = component.getPossibleParts();
            if (parts.isEmpty()) {
                continue;
            }
            IToolPart part = parts.iterator().next();
            String name = partName(part);
            counts.merge(name, 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .map(e -> e.getKey() + " \u00d7" + e.getValue())
                .toArray(String[]::new);
    }

    private String partName(IToolPart part) {
        if (part instanceof Item) {
            String key = ((Item) part).getTranslationKey() + ".name";
            String localized = I18n.format(key);
            if (!localized.equals(key)) {
                return localized;
            }
        }
        ItemStack stack = part.getItemstackWithMaterial(Material.UNKNOWN);
        return stack.isEmpty() ? "" : stack.getDisplayName();
    }

    private void buildModifiers(BookData book) {
        SectionData section = findSection(book, "modifiers");
        if (section == null) {
            return;
        }

        List<IModifier> modifiers = TinkerRegistry.getAllModifiers().stream()
                .filter(m -> m.getClass().getName().startsWith(PKG + ".modifiers"))
                .sorted(Comparator.comparing(IModifier::getIdentifier))
                .collect(Collectors.toList());
        if (modifiers.isEmpty()) {
            return;
        }

        ContentListing listing = new ContentListing();
        listing.title = book.translate("modifiers");
        addPage(section, "modifiers_index", listing);

        String[] demoTools = TinkerRegistry.getTools().stream()
                .filter(GadgetsBookTransformer::isOurs)
                .map(tool -> tool.getRegistryName().toString())
                .toArray(String[]::new);

        for (IModifier modifier : modifiers) {
            ContentModifier content = new ContentModifier(modifier);

            List<String> lines = descLines(modifier);
            content.text = prose(book, "modifiers." + modifier.getIdentifier() + ".text",
                    lines.isEmpty() ? null : lines.get(0));
            content.effects = bullets(book, "modifiers." + modifier.getIdentifier() + ".effects",
                    lines.size() > 1 ? lines.subList(1, lines.size()) : Lists.newArrayList());
            if (demoTools.length > 0) {
                content.demoTool = demoTools;
            }

            PageData page = addPage(section, modifier.getIdentifier(), content);
            listing.addEntry(modifier.getLocalizedName(), page);
        }
    }

    private void buildMaterials(BookData book) {
        SectionData section = findSection(book, "materials");
        if (section == null) {
            return;
        }

        ContentListing listing = new ContentListing();
        listing.title = book.translate("materials");
        boolean listingUsed = false;

        for (String stat : PART_STAT_ORDER) {
            IMaterialStats template = Material.UNKNOWN.getStats(stat);
            if (template == null) {
                continue;
            }

            List<Material> materials = TinkerRegistry.getAllMaterials().stream()
                    .filter(m -> !m.isHidden())
                    .filter(Material::hasItems)
                    .filter(m -> m.hasStats(stat) && isUsable(stat, m))
                    .sorted(Comparator.comparing(Material::getLocalizedName))
                    .collect(Collectors.toList());
            if (materials.isEmpty()) {
                continue;
            }

            if (!listingUsed) {
                addPage(section, "materials_index", listing);
                listingUsed = true;
            }

            String partName = book.strings.containsKey("materials." + stat)
                    ? book.translate("materials." + stat)
                    : template.getLocalizedName();

            int pagesBefore = section.pages.size();
            List<ContentPageIconList> overviews =
                    ContentPageIconList.getPagesNeededForItemCount(materials.size(), section, stat);
            List<PageData> overviewPages = new ArrayList<>(
                    section.pages.subList(pagesBefore, section.pages.size()));
            for (int i = 0; i < overviews.size() && i < overviewPages.size(); i++) {
                overviews.get(i).title = partName;
                PageData overviewPage = overviewPages.get(i);
                overviewPage.name = stat + "_overview_" + i;
                if (i == 0) {
                    listing.addEntry(partName, overviewPage);
                }
            }

            Map<Material, PageData> pages = new LinkedHashMap<>();
            int index = 0;
            for (List<Material> group : Lists.partition(materials, 3)) {
                ContentSingleStatMultMaterial content = new ContentSingleStatMultMaterial(group, stat);
                PageData page = addPage(section, stat + "_" + index++, content);
                for (Material material : group) {
                    pages.put(material, page);
                }
            }

            int overviewIndex = 0;
            for (Material material : materials) {
                SizedBookElement icon;
                if (!material.getRepresentativeItem().isEmpty()) {
                    icon = new ElementItem(0, 0, 1f, material.getRepresentativeItem());
                } else {
                    icon = new ElementImage(ImageData.MISSING);
                }

                while (overviewIndex < overviews.size()
                        && !overviews.get(overviewIndex).addLink(
                                icon, material.getLocalizedNameColored(), pages.get(material))) {
                    overviewIndex++;
                }
            }
        }
    }

    private static boolean isOurs(ToolCore tool) {
        return tool.getRegistryName() != null
                && TinkersGadgets.MOD_ID.equals(tool.getRegistryName().getNamespace());
    }

    
    private static boolean isUsable(String stat, Material material) {
        for (IToolPart part : TinkerRegistry.getToolParts()) {
            if (part.hasUseForStat(stat) && part.canUseMaterial(material)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> descLines(IModifier modifier) {
        String desc = modifier.getLocalizedDesc();
        if (desc == null || desc.isEmpty()) {
            return Lists.newArrayList();
        }
        return Arrays.stream(desc.split("\n"))
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .collect(Collectors.toList());
    }

    private static TextData[] text(BookData book, String key) {
        String raw = book.strings.get(key);
        if (raw == null || raw.isEmpty()) {
            return new TextData[0];
        }
        return lines(raw.split(LINE_BREAK));
    }

    private static TextData[] prose(BookData book, String key, String fallback) {
        TextData[] written = text(book, key);
        if (written.length > 0) {
            return written;
        }
        if (fallback == null || fallback.isEmpty()) {
            return new TextData[0];
        }
        return lines(fallback.split("\n"));
    }

    private static String[] bullets(BookData book, String key, List<String> fallback) {
        String raw = book.strings.get(key);
        if (raw != null && !raw.isEmpty()) {
            List<String> written = new ArrayList<>();
            for (String line : raw.split(LINE_BREAK)) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    written.add(trimmed);
                }
            }
            if (!written.isEmpty()) {
                return written.toArray(new String[0]);
            }
        }
        return fallback == null ? new String[0] : fallback.toArray(new String[0]);
    }

    private static TextData[] lines(String[] source) {
        List<TextData> result = new ArrayList<>();
        for (String line : source) {
            if (!result.isEmpty()) {
                result.add(new TextData("\n"));
            }
            result.add(new TextData(line));
        }
        return result.toArray(new TextData[0]);
    }

    private static SectionData findSection(BookData book, String name) {
        for (SectionData section : book.sections) {
            if (name.equals(section.name)) {
                return section;
            }
        }
        return null;
    }

    private static PageData addPage(SectionData section, String name, PageContent content) {
        PageData page = new PageData(true);
        page.source = section.source;
        page.parent = section;
        page.name = name;
        page.content = content;
        page.load();
        section.pages.add(page);
        return page;
    }
}
