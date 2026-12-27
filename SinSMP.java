package com.sinsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Arrays;

public class SinSMP extends JavaPlugin {

    public NamespacedKey sinKey;
    public NamespacedKey tomeKey;
    public NamespacedKey envyWeaponKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        sinKey = new NamespacedKey(this, "player_sin");
        tomeKey = new NamespacedKey(this, "sin_tome");
        envyWeaponKey = new NamespacedKey(this, "envy_weapon");

        getCommand("sin").setExecutor(new SinCommand(this));
        getCommand("sin").setTabCompleter(new SinCommand(this));
        getServer().getPluginManager().registerEvents(new SinListener(this), this);

        registerSinTomeRecipe();
        startPassiveTask();

        getLogger().info("SinSMP has been enabled!");
    }

    public SinType getPlayerSin(Player player) {
        String saved = getConfig().getString("players." + player.getUniqueId(), "NONE");
        SinType type = SinType.fromString(saved);
        return type != null ? type : SinType.NONE;
    }

    public void setPlayerSin(Player player, SinType sin) {
        SinType oldSin = getPlayerSin(player);
        cleanupOldSin(player, oldSin);

        getConfig().set("players." + player.getUniqueId(), sin.name());
        saveConfig();

        applyNewSin(player, sin);
        player.sendMessage(ChatColor.DARK_GRAY + "[" + ChatColor.RED + "SinSMP" + ChatColor.DARK_GRAY + "] "
                + ChatColor.WHITE + "Your Sin is now " + sin.getFormattedName() + ChatColor.WHITE + "!");
    }

    private void cleanupOldSin(Player player, SinType oldSin) {
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.RESISTANCE);
        player.removePotionEffect(PotionEffectType.STRENGTH);

        AttributeInstance blockReach = player.getAttribute(Attribute.PLAYER_BLOCK_INTERACTION_RANGE);
        AttributeInstance entityReach = player.getAttribute(Attribute.PLAYER_ENTITY_INTERACTION_RANGE);
        if (blockReach != null) blockReach.setBaseValue(4.5);
        if (entityReach != null) entityReach.setBaseValue(3.0);

        if (oldSin == SinType.ENVY) {
            for (ItemStack item : player.getInventory().getContents()) {
                if (isEnvyWeapon(item)) {
                    player.getInventory().remove(item);
                }
            }
        }
    }

    private void applyNewSin(Player player, SinType sin) {
        if (sin == SinType.ENVY) {
            boolean hasWeapon = false;
            for (ItemStack item : player.getInventory().getContents()) {
                if (isEnvyWeapon(item)) {
                    hasWeapon = true;
                    break;
                }
            }
            if (!hasWeapon) {
                player.getInventory().addItem(createEnvyWeapon());
            }
        } else if (sin == SinType.WRATH) {
            AttributeInstance blockReach = player.getAttribute(Attribute.PLAYER_BLOCK_INTERACTION_RANGE);
            AttributeInstance entityReach = player.getAttribute(Attribute.PLAYER_ENTITY_INTERACTION_RANGE);
            if (blockReach != null) blockReach.setBaseValue(4.5);
            if (entityReach != null) entityReach.setBaseValue(4.5);
        }
    }

    private void startPassiveTask() {
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                SinType sin = getPlayerSin(player);
                switch (sin) {
                    case PRIDE -> {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 1, true, false, true));
                        enchantPrideArmor(player);
                    }
                    case ENVY -> {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 0, true, false, true));
                        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 1, true, false, true));
                    }
                    case WRATH -> {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 0, true, false, true));
                        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 0, true, false, true));
                    }
                    default -> {}
                }
            }
        }, 20L, 20L);
    }

    private void enchantPrideArmor(Player player) {
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor != null && armor.getType() != Material.AIR) {
                if (armor.getEnchantmentLevel(Enchantment.PROTECTION) < 4) {
                    armor.addUnsafeEnchantment(Enchantment.PROTECTION, 4);
                }
                if (armor.getEnchantmentLevel(Enchantment.UNBREAKING) < 3) {
                    armor.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);
                }
                if (armor.getEnchantmentLevel(Enchantment.MENDING) < 1) {
                    armor.addUnsafeEnchantment(Enchantment.MENDING, 1);
                }
            }
        }
    }

    public ItemStack createSinTome() {
        ItemStack tome = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = tome.getItemMeta();
        meta.setDisplayName(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Tome of Sins");
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Right-click to choose your",
                ChatColor.GRAY + "Deadly Sin class!"
        ));
        meta.getPersistentDataContainer().set(tomeKey, PersistentDataType.BYTE, (byte) 1);
        tome.setItemMeta(meta);
        return tome;
    }

    public boolean isSinTome(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(tomeKey, PersistentDataType.BYTE);
    }

    public ItemStack createEnvyWeapon() {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GREEN + "" + ChatColor.BOLD + "Blade of Envy");
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Functions as a Sword, Axe, and Pickaxe.",
                ChatColor.YELLOW + "Shift + Right-Click: " + ChatColor.WHITE + "Unleash Envy (2m buff, 30s CD)"
        ));
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        meta.getPersistentDataContainer().set(envyWeaponKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isEnvyWeapon(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(envyWeaponKey, PersistentDataType.BYTE);
    }

    private void registerSinTomeRecipe() {
        NamespacedKey recipeKey = new NamespacedKey(this, "sin_tome_recipe");
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, createSinTome());
        recipe.shape(" D ", "DND", " D ");
        recipe.setIngredient('D', Material.DIAMOND_BLOCK);
        recipe.setIngredient('N', Material.NETHER_STAR);
        Bukkit.addRecipe(recipe);
    }
}
