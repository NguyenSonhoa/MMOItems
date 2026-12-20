package local.qa;

import io.lumine.mythic.lib.api.item.NBTItem;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.ItemStats;
import net.Indyuce.mmoitems.api.item.mmoitem.MMOItem;
import net.Indyuce.mmoitems.api.item.mmoitem.LiveMMOItem;
import net.Indyuce.mmoitems.stat.data.DoubleData;
import net.Indyuce.mmoitems.stat.data.MaterialData;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.Indyuce.mmoitems.api.Type;
import net.Indyuce.mmoitems.manager.RecipeManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Set;
import java.util.logging.Level;

/** Ephemeral local console probe. No players, disk writes or live data required. */
public final class MMOItemsQA extends JavaPlugin {
    private static final String TAG = "MIQA_263_STRING";
    private static final String NUMBER = "MIQA_263_DOUBLE";
    private static final String VALUE = "Kiếm thử 26.3";
    private byte[] priorResult;
    private String recipeSnapshot;
    private int runs;

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof ConsoleCommandSender) || !command.getName().equals("miqa")) return true;
        ++runs;
        try {
            runChecks();
        } catch (RuntimeException | LinkageError | AssertionError failure) {
            getLogger().log(Level.SEVERE, "MIQA FAIL run=" + runs, failure);
        }
        return true;
    }

    private void runChecks() {
        require(Bukkit.isPrimaryThread(), "Probe must run on server thread");
        require("26.3".equals(Bukkit.getMinecraftVersion()), "Unexpected Minecraft version");
        MMOItems plugin = MMOItems.plugin;
        require(plugin != null && plugin.isEnabled(), "MMOItems is not enabled");
        ItemStack sword = plugin.getItem("SWORD", "KATANA");
        checkSword(sword, "generated");
        ItemStack original = sword.clone();
        ItemMeta meta = sword.getItemMeta();
        Set<String> originalTags = Set.copyOf(NBTItem.get(sword).getTags());
        require(!originalTags.contains(TAG) && !originalTags.contains(NUMBER), "Unexpected QA tags on template");

        ItemStack tagged = NBTItem.get(sword).setString(TAG, VALUE).setDouble(NUMBER, 26.375).toItem();
        require(original.equals(sword), "Original item changed during NBT write");
        ItemStack restored = ItemStack.deserializeBytes(tagged.serializeAsBytes());
        checkSword(restored, "serialized with extra tags");
        NBTItem nbt = NBTItem.get(restored);
        require(VALUE.equals(nbt.getString(TAG)) && nbt.getDouble(NUMBER) == 26.375, "Custom tags lost");
        require(nbt.getTags().containsAll(originalTags), "Original NBT keys lost after write");
        ItemStack clean = nbt.removeTag(TAG, NUMBER).toItem();
        byte[] serialized = clean.serializeAsBytes();
        ItemStack result = ItemStack.deserializeBytes(serialized);
        checkSword(result, "serialized after tag removal");
        NBTItem cleaned = NBTItem.get(result);
        require(!cleaned.hasTag(TAG) && !cleaned.hasTag(NUMBER), "Custom tags were not removed");
        require(originalTags.equals(cleaned.getTags()), "Original tag set changed after removal");
        require(meta.equals(result.getItemMeta()), "Item metadata changed during round trip");
        require(original.equals(result), "Item or its components changed during round trip");
        if (priorResult != null) checkSword(ItemStack.deserializeBytes(priorResult), "prior run item");

        MMOItem milk = new MMOItem(Type.CONSUMABLE, "MIQA_MILK");
        milk.setData(ItemStats.MATERIAL, new MaterialData(Material.MILK_BUCKET));
        milk.setData(ItemStats.CONSUME_SECONDS, new DoubleData(0.75));
        ItemStack drink = milk.newBuilder().build();
        Consumable expected = new ItemStack(Material.MILK_BUCKET).getData(DataComponentTypes.CONSUMABLE);
        Consumable actual = drink.getData(DataComponentTypes.CONSUMABLE);
        require(actual.consumeSeconds() == 0.75f, "consumption time");
        require(expected.animation().equals(actual.animation()) && expected.sound().equals(actual.sound())
            && expected.hasConsumeParticles() == actual.hasConsumeParticles()
            && !expected.consumeEffects().isEmpty() && expected.consumeEffects().equals(actual.consumeEffects()), "lost milk defaults");
        DoubleData restoredTime = (DoubleData) new LiveMMOItem(ItemStack.deserializeBytes(drink.serializeAsBytes())).getData(ItemStats.CONSUME_SECONDS);
        require(restoredTime.getValue() == 0.75, "lost time on read");
        String initial = PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        plugin.getServerAdapter().setDisplayName(original,meta,"§6[{name}]");
        require(("[" + initial + "]").equals(PlainTextComponentSerializer.plainText().serialize(meta.displayName())), "display name");
        getLogger().info("MIQA components OK milk time=0.75 animation=" + actual.animation() + " effects=" + actual.consumeEffects().size() + " sound=" + actual.sound() + " name=equal");
        RecipeManager manager = plugin.getRecipes();
        int legacy = manager.getBukkitRecipes().size();
        int custom = manager.getCustomRecipes().size();
        int bookless = manager.getBooklessRecipes().size();
        String recipes = legacy + "/" + custom + "/" + bookless;
        require(legacy + custom + bookless > 0, "No bundled recipes loaded");
        require(recipeSnapshot == null || recipeSnapshot.equals(recipes),
                "Recipe counts changed from " + recipeSnapshot + " to " + recipes);
        getLogger().info("MIQA PASS run=" + runs + " mc=" + Bukkit.getMinecraftVersion()
                + " item=SWORD:KATANA dmg=7 tags=" + originalTags.size() + " bytes=" + serialized.length
                + " nbt=string+double+remove metadata=equal item=equal previous=" + (priorResult != null)
                + " recipes(legacy/custom/bookless)=" + recipes);
        priorResult = serialized;
        recipeSnapshot = recipes;
    }

    private static void checkSword(ItemStack item, String stage) {
        require(item != null && item.getType() == Material.IRON_SWORD && item.getAmount() == 1, stage + " material/amount");
        require("KATANA".equals(MMOItems.getID(item)), stage + " ID");
        Type type = MMOItems.getType(item);
        require(type != null && "SWORD".equals(type.getId()), stage + " type");
        ItemMeta meta = item.getItemMeta();
        require(meta != null && meta.hasDisplayName() && meta.hasLore(), stage + " name or lore");
        NBTItem nbt = NBTItem.get(item);
        require("RARE".equals(nbt.getString("MMOITEMS_TIER")), stage + " tier");
        require(nbt.getDouble("MMOITEMS_ATTACK_DAMAGE") == 7.0, stage + " damage");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
