package com.claudechat.mwparts;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;

/** Client command /mwparts: lists Modern Warfare attachments compatible with a gun, or guns for an attachment. */
@Mod(modid = "mwparts", name = "MW Parts Lookup", version = "1.0.0", clientSideOnly = true,
     acceptedMinecraftVersions = "[1.10.2]", acceptableRemoteVersions = "*")
public class MWParts {
    private static Class<?> weaponCls, attachCls;
    private static Method mCompat, mCategory, mDefault, mPermanent;

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        try {
            weaponCls = Class.forName("com.vicmatskiv.weaponlib.Weapon");
            attachCls = Class.forName("com.vicmatskiv.weaponlib.ItemAttachment");
            mCompat = weaponCls.getMethod("getCompatibleAttachments");
            mCategory = attachCls.getMethod("getCategory");
            Class<?> ca = Class.forName("com.vicmatskiv.weaponlib.CompatibleAttachment");
            mDefault = ca.getMethod("isDefault");
            mPermanent = ca.getMethod("isPermanent");
        } catch (Throwable t) {
            System.out.println("[MW Parts] Modern Warfare not found: " + t);
            weaponCls = null;
        }
        ClientCommandHandler.instance.func_71560_a(new Cmd());
    }

    // ------------------------------------------------------------------
    static final String[][] CAT = { { "SCOPE", "スコープ" }, { "GRIP", "グリップ" }, { "SILENCER", "サプレッサー" }, { "LASER", "レーザー" },
            { "MAGAZINE", "マガジン" }, { "BULLET", "弾" }, { "EXTRA", "その他" }, { "SKIN", "スキン" } };

    static String catName(String c) {
        for (String[] k : CAT) if (k[0].equals(c)) return k[1];
        return c.startsWith("EXTRA") ? "その他" : c;
    }
    static int catOrder(String c) {
        for (int i = 0; i < CAT.length; i++) if (CAT[i][0].equals(c)) return i;
        return c.startsWith("EXTRA") ? 6 : 99;
    }

    static String name(Item i) {
        try { return new ItemStack(i, 1, 0).func_82833_r(); } catch (Throwable t) { return String.valueOf(id(i)); }
    }
    static String id(Item i) {
        ResourceLocation r = Item.field_150901_e.func_177774_c(i);
        return r == null ? "?" : r.toString();
    }
    static String key(String s) { return s.toLowerCase().replaceAll("[^a-z0-9]", ""); }

    static List<Item> guns() {
        List<Item> l = new ArrayList<Item>();
        if (weaponCls == null) return l;
        for (Item i : Item.field_150901_e) if (weaponCls.isInstance(i)) l.add(i);
        return l;
    }

    @SuppressWarnings("unchecked")
    static Map<Object, Object> compat(Item gun) {
        try { Object m = mCompat.invoke(gun); return m instanceof Map ? (Map<Object, Object>) m : null; }
        catch (Throwable t) { return null; }
    }

    static String category(Object attachment) {
        try { return String.valueOf(mCategory.invoke(attachment)); } catch (Throwable t) { return "?"; }
    }

    static boolean flag(Method m, Object o) {
        try { return o != null && Boolean.TRUE.equals(m.invoke(o)); } catch (Throwable t) { return false; }
    }

    /** Best match by id path or display name: exact first, then contains. */
    static List<Item> find(Collection<Item> items, String q) {
        String k = key(q);
        List<Item> exact = new ArrayList<Item>(), part = new ArrayList<Item>();
        for (Item i : items) {
            String a = key(id(i).replaceFirst("^[^:]*:", "")), b = key(name(i));
            if (a.equals(k) || b.equals(k)) exact.add(i);
            else if (a.contains(k) || b.contains(k)) part.add(i);
        }
        return exact.isEmpty() ? part : exact;
    }

    static List<Item> attachments() {
        List<Item> l = new ArrayList<Item>();
        if (attachCls == null) return l;
        for (Item i : Item.field_150901_e) if (attachCls.isInstance(i)) l.add(i);
        return l;
    }

    // ------------------------------------------------------------------
    static class Cmd extends CommandBase {
        @Override public String func_71517_b() { return "mwparts"; }
        @Override public String func_71518_a(ICommandSender s) { return "/mwparts [銃の名前] ／ /mwparts find <パーツ名> ／ /mwparts skins [銃の名前]"; }
        @Override public boolean func_184882_a(MinecraftServer m, ICommandSender s) { return true; }
        @Override public int func_82362_a() { return 0; }

        private static void say(ICommandSender s, String t) { s.func_145747_a(new TextComponentString(t)); }

        @Override
        public void func_184881_a(MinecraftServer server, ICommandSender s, String[] args) throws CommandException {
            if (weaponCls == null) { say(s, "§cModern Warfare が見つかりません"); return; }
            if (args.length >= 1 && args[0].equalsIgnoreCase("find")) { findGuns(s, join(args, 1)); return; }
            boolean skins = args.length >= 1 && args[0].equalsIgnoreCase("skins");
            String q = join(args, skins ? 1 : 0);
            Item gun = null;
            if (q.isEmpty()) {
                ItemStack held = Minecraft.func_71410_x().field_71439_g.func_184614_ca();
                if (held != null && weaponCls.isInstance(held.func_77973_b())) gun = held.func_77973_b();
                else if (held != null && attachCls.isInstance(held.func_77973_b())) { findGuns(s, null, held.func_77973_b()); return; }
                else { say(s, "§e銃かパーツを手に持つか、名前を指定してください。§7 " + func_71518_a(s)); return; }
            } else {
                List<Item> m = find(guns(), q);
                if (m.isEmpty()) { say(s, "§c「" + q + "」に一致する銃がありません"); return; }
                if (m.size() > 1) {
                    StringBuilder b = new StringBuilder("§e複数あります: §f");
                    for (int i = 0; i < m.size() && i < 15; i++) b.append(i > 0 ? "、" : "").append(name(m.get(i)));
                    if (m.size() > 15) b.append(" ほか").append(m.size() - 15).append("件");
                    say(s, b.toString());
                    return;
                }
                gun = m.get(0);
            }
            showGun(s, gun, skins);
        }

        private void showGun(ICommandSender s, Item gun, boolean skins) {
            Map<Object, Object> c = compat(gun);
            if (c == null) { say(s, "§cパーツ情報を読めませんでした"); return; }
            Map<String, List<String>> by = new LinkedHashMap<String, List<String>>();
            List<String> cats = new ArrayList<String>();
            for (Map.Entry<Object, Object> en : c.entrySet()) {
                String cat = category(en.getKey());
                if (!by.containsKey(cat)) { by.put(cat, new ArrayList<String>()); cats.add(cat); }
                String n = name((Item) en.getKey());
                if (flag(mPermanent, en.getValue())) n += "§8(固定)§f";
                else if (flag(mDefault, en.getValue())) n += "§8(標準)§f";
                by.get(cat).add(n);
            }
            java.util.Collections.sort(cats, (a, b) -> catOrder(a) - catOrder(b));
            say(s, "§6=== " + name(gun) + " に付けられるパーツ ===");
            for (String cat : cats) {
                List<String> l = by.get(cat);
                if (cat.equals("SKIN") && !skins) { say(s, "§b" + catName(cat) + "§7: " + l.size() + "種（/mwparts skins で一覧）"); continue; }
                say(s, "§b" + catName(cat) + "§7: §f" + String.join("§7、§f", l));
            }
            if (!by.containsKey("SCOPE")) say(s, "§bスコープ§7: なし");
        }

        private void findGuns(ICommandSender s, String q) {
            if (q.isEmpty()) {
                ItemStack held = Minecraft.func_71410_x().field_71439_g.func_184614_ca();
                if (held != null && attachCls.isInstance(held.func_77973_b())) { findGuns(s, null, held.func_77973_b()); return; }
                say(s, "§e/mwparts find <パーツ名>（例: /mwparts find acog）");
                return;
            }
            List<Item> m = find(attachments(), q);
            if (m.isEmpty()) { say(s, "§c「" + q + "」に一致するパーツがありません"); return; }
            if (m.size() > 1) {
                StringBuilder b = new StringBuilder("§e複数あります: §f");
                for (int i = 0; i < m.size() && i < 15; i++) b.append(i > 0 ? "、" : "").append(name(m.get(i)));
                if (m.size() > 15) b.append(" ほか").append(m.size() - 15).append("件");
                say(s, b.toString());
                return;
            }
            findGuns(s, null, m.get(0));
        }

        private void findGuns(ICommandSender s, String unused, Item part) {
            TreeSet<String> names = new TreeSet<String>();
            for (Item g : guns()) {
                Map<Object, Object> c = compat(g);
                if (c != null && c.containsKey(part)) names.add(name(g));
            }
            say(s, "§6=== " + name(part) + " §7(" + catName(category(part)) + ")§6 を付けられる銃: " + names.size() + "丁 ===");
            if (!names.isEmpty()) say(s, "§f" + String.join("§7、§f", names));
        }

        private static String join(String[] a, int from) {
            StringBuilder b = new StringBuilder();
            for (int i = from; i < a.length; i++) b.append(i > from ? " " : "").append(a[i]);
            return b.toString().trim();
        }

        @Override
        public List<String> func_184883_a(MinecraftServer m, ICommandSender s, String[] args, BlockPos pos) {
            List<String> opts = new ArrayList<String>();
            if (args.length == 1) { opts.add("find"); opts.add("skins"); for (Item g : guns()) opts.add(id(g).replaceFirst("^[^:]*:", "")); }
            else if (args.length == 2 && args[0].equalsIgnoreCase("find")) for (Item a : attachments()) opts.add(id(a).replaceFirst("^[^:]*:", ""));
            else if (args.length == 2 && args[0].equalsIgnoreCase("skins")) for (Item g : guns()) opts.add(id(g).replaceFirst("^[^:]*:", ""));
            return func_175762_a(args, opts);
        }
    }
}
