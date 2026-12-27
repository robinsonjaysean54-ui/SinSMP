package com.sinsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class SinListener implements Listener {

    private final SinSMP plugin;
    private final Random random = new Random();
    private final Map<UUID, Long> envyCooldowns = new HashMap<>();

    private static final Set<PotionEffectType> POSITIVE_EFFECTS = Set.of(
            PotionEffectType.SPEED, PotionEffectType.HASTE, PotionEffectType.STRENGTH,
            PotionEffectType.JUMP_BOOST, PotionEffectType.REGENERATION, PotionEffectType.RESISTANCE,
            PotionEffectType.FIRE_RESISTANCE, PotionEffectType.WATER_BREATHING, PotionEffectType.INVISIBILITY,
            PotionEffectType.NIGHT_VISION, PotionEffectType.HEALTH_BOOST, PotionEffectType.ABSORPTION,
            PotionEffectType.SATURATION, PotionEffectType.LUCK, PotionEffectType.SLOW_FALLING,
            PotionEffectType.CONDUIT_POWER, PotionEffectType.DOLPHINS_GRACE, PotionEffectType.HERO_OF_THE_VILLAGE
    );

    public SinListener(SinSMP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        SinType sin = plugin.getPlayerSin(player);
        if (sin == SinType.WRATH) {
            player.getAttribute(org.bukkit.attribute.Attribute.PLAYER_BLOCK_INTERACTION_RANGE).setBaseValue(4.5);
            player.getAttribute(org.bukkit.attribute.Attribute.PLAYER_ENTITY_INTERACTION_RANGE).setBaseValue(4.5);
        }
    }

    @EventHandler
    public void onTomeUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (plugin.isSinTome(item)) {
            event.setCancelled(true);
            openSinSelector(player);
        }
    }

    private void openSinSelector(Player player) {
        Inventory gui = Bukkit.createInventory(null, 27, ChatColor.DARK_PURPLE + "Choose Your Sin");
        gui.setItem(10, createGuiIcon(Material.GOLD_BLOCK, SinType.GREED, "Auto-smelt, massive ore drops, 1-item trades, XP boost"));
        gui.setItem(11, createGuiIcon(Material.GOLDEN_APPLE, SinType.PRIDE, "Speed 2, OP Golden Apples, Auto-Prot 4 armor, Hostile mob immunity"));
        gui.setItem(12, createGuiIcon(Material.NETHERITE_SWORD, SinType.ENVY, "Multi-tool Blade of Envy, Speed 1 & Resistance 2"));
        gui.setItem(13, createGuiIcon(Material.BLAZE_POWDER, SinType.WRATH, "4.5 Reach, 2x Armor durability, Extended potions, Speed 1 & Strength 1"));
        gui.setItem(14, createGuiIcon(Material.BLUE_ICE, SinType.SLOTH, "Coming soon..."));
        gui.setItem(15, createGuiIcon(Material.COOKED_BEEF, SinType.GLUTTONY, "Coming soon..."));
        gui.setItem(16, createGuiIcon(Material.ROSE_BUSH, SinType.LUST, "Coming soon..."));
        player.openInventory(gui);
    }

    private ItemStack createGuiIcon(Material mat, SinType sin, String desc) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(sin.getFormattedName());
        meta.setLore(List.of(ChatColor.GRAY + desc));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onGuiClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(ChatColor.DARK_PURPLE + "Choose Your Sin")) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player) || event.getCurrentItem() == null) return;

        SinType chosen = switch (event.getSlot()) {
            case 10 -> SinType.GREED;
            case 11 -> SinType.PRIDE;
            case 12 -> SinType.ENVY;
            case 13 -> SinType.WRATH;
            case 14 -> SinType.SLOTH;
            case 15 -> SinType.GLUTTONY;
            case 16 -> SinType.LUST;
            default -> null;
        };

        if (chosen != null) {
            for (ItemStack item : player.getInventory().getContents()) {
                if (plugin.isSinTome(item)) {
                    item.setAmount(item.getAmount() - 1);
                    break;
                }
            }
            plugin.setPlayerSin(player, chosen);
            player.closeInventory();
        }
    }

    // 1. GREED MECHANICS
    @EventHandler
    public void onGreedXp(PlayerExpChangeEvent event) {
        if (plugin.getPlayerSin(event.getPlayer()) == SinType.GREED) {
            event.setAmount(event.getAmount() * 2);
        }
    }

    @EventHandler
    public void onGreedMine(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (plugin.getPlayerSin(player) != SinType.GREED) return;

        Material blockType = event.getBlock().getType();
        if (blockType == Material.ANCIENT_DEBRIS) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!isIronToNetheritePickaxe(tool.getType())) return;

        Material smeltedDrop = getSmeltedOreResult(blockType);
        if (smeltedDrop != null) {
            event.setDropItems(false);
            int fortuneLevel = tool.getEnchantmentLevel(Enchantment.FORTUNE);
            int amount = (fortuneLevel >= 3)
                    ? random.nextInt(16) + 25
                    : random.nextInt(4) + 2;

            event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), new ItemStack(smeltedDrop, amount));
        } else {
            event.setDropItems(false);
            for (ItemStack drop : event.getBlock().getDrops(tool)) {
                drop.setAmount(drop.getAmount() * 2);
                event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), drop);
            }
        }
    }

    private boolean isIronToNetheritePickaxe(Material mat) {
        return mat == Material.IRON_PICKAXE || mat == Material.DIAMOND_PICKAXE || mat == Material.NETHERITE_PICKAXE;
    }

    private Material getSmeltedOreResult(Material ore) {
        return switch (ore) {
            case IRON_ORE, DEEPSLATE_IRON_ORE -> Material.IRON_INGOT;
            case GOLD_ORE, DEEPSLATE_GOLD_ORE -> Material.GOLD_INGOT;
            case COPPER_ORE, DEEPSLATE_COPPER_ORE -> Material.COPPER_INGOT;
            case COAL_ORE, DEEPSLATE_COAL_ORE -> Material.COAL;
            case DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE -> Material.DIAMOND;
            case EMERALD_ORE, DEEPSLATE_EMERALD_ORE -> Material.EMERALD;
            case LAPIS_ORE, DEEPSLATE_LAPIS_ORE -> Material.LAPIS_LAZULI;
            case REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE -> Material.REDSTONE;
            case NETHER_GOLD_ORE -> Material.GOLD_INGOT;
            case NETHER_QUARTZ_ORE -> Material.QUARTZ;
            default -> null;
        };
    }

    @EventHandler
    public void onGreedTradeOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (plugin.getPlayerSin(player) != SinType.GREED) return;

        if (event.getInventory() instanceof MerchantInventory merchantInv) {
            List<MerchantRecipe> modifiedRecipes = new ArrayList<>();
            for (MerchantRecipe old : merchantInv.getMerchant().getRecipes()) {
                MerchantRecipe cheap = new MerchantRecipe(old.getResult(), 999999);
                cheap.setExperienceReward(old.hasExperienceReward());
                cheap.setVillagerExperience(old.getVillagerExperience());

                List<ItemStack> newIngredients = new ArrayList<>();
                for (ItemStack ing : old.getIngredients()) {
                    if (ing != null && ing.getType() != Material.AIR) {
                        ItemStack one = ing.clone();
                        one.setAmount(1);
                        newIngredients.add(one);
                    }
                }
                cheap.setIngredients(newIngredients);
                modifiedRecipes.add(cheap);
            }
            merchantInv.getMerchant().setRecipes(modifiedRecipes);
        }
    }

    // 2. PRIDE MECHANICS
    @EventHandler
    public void onPrideEat(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        if (plugin.getPlayerSin(player) != SinType.PRIDE) return;

        if (event.getItem().getType() == Material.GOLDEN_APPLE) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 400, 1));
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 6000, 0));
            player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 6000, 0));
            player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 2400, 3));
        }
    }

    @EventHandler
    public void onPrideShieldDisable(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (plugin.getPlayerSin(player) != SinType.PRIDE) return;

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.hasCooldown(Material.SHIELD)) {
                int current = player.getCooldown(Material.SHIELD);
                player.setCooldown(Material.SHIELD, current / 2);
            }
        }, 1L);
    }

    @EventHandler
    public void onPrideMobTarget(EntityTargetLivingEntityEvent event) {
        if (!(event.getTarget() instanceof Player player)) return;
        if (plugin.getPlayerSin(player) != SinType.PRIDE) return;

        if (event.getEntity() instanceof Monster || event.getEntity() instanceof Slime
                || event.getEntity() instanceof Phantom || event.getEntity() instanceof Ghast
                || event.getEntity() instanceof Shulker) {
            event.setCancelled(true);
        }
    }

    // 3. ENVY MECHANICS
    @EventHandler
    public void onEnvyToolSwap(BlockDamageEvent event) {
        Player player = event.getPlayer();
        if (plugin.getPlayerSin(player) != SinType.ENVY) return;

        ItemStack item = player.getInventory().getItemInMainHand();
        if (!plugin.isEnvyWeapon(item)) return;

        Material block = event.getBlock().getType();
        String name = block.name();
        if (name.contains("LOG") || name.contains("WOOD") || name.contains("PLANK") || name.contains("CHEST")) {
            item.setType(Material.NETHERITE_AXE);
        } else if (name.contains("STONE") || name.contains("ORE") || name.contains("DEEPSLATE")
                || name.contains("OBSIDIAN") || name.contains("BRICK") || name.contains("NETHERRACK")) {
            item.setType(Material.NETHERITE_PICKAXE);
        } else {
            item.setType(Material.NETHERITE_SWORD);
        }
    }

    @EventHandler
    public void onEnvyAttackSwap(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        ItemStack item = player.getInventory().getItemInMainHand();
        if (plugin.isEnvyWeapon(item)) {
            item.setType(Material.NETHERITE_SWORD);
        }
    }

    @EventHandler
    public void onEnvyAnvil(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getItem(0);
        ItemStack second = event.getInventory().getItem(1);
        if (plugin.isEnvyWeapon(first) && second != null) {
            ItemStack result = first.clone();
            if (second.getItemMeta() instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta bookMeta) {
                for (var entry : bookMeta.getStoredEnchants().entrySet()) {
                    if (entry.getKey().equals(Enchantment.SHARPNESS) || entry.getKey().equals(Enchantment.EFFICIENCY)) {
                        result.addUnsafeEnchantment(entry.getKey(), Math.min(5, entry.getValue()));
                    }
                }
                event.setResult(result);
            }
        }
    }

    @EventHandler
    public void onEnvyAbility(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        if (!player.isSneaking()) return;
        if (plugin.getPlayerSin(player) != SinType.ENVY) return;
        if (!plugin.isEnvyWeapon(event.getItem())) return;

        long now = System.currentTimeMillis();
        long lastUsed = envyCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now - lastUsed < 30_000) {
            long left = (30_000 - (now - lastUsed)) / 1000;
            player.sendMessage(ChatColor.RED + "Envy ability on cooldown for " + left + "s!");
            return;
        }

        envyCooldowns.put(player.getUniqueId(), now);
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 2400, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 2400, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 2400, 2));
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + "Envy Unleashed!");
    }

    // 4. WRATH MECHANICS
    @EventHandler
    public void onWrathArmorDurability(PlayerItemDamageEvent event) {
        Player player = event.getPlayer();
        if (plugin.getPlayerSin(player) != SinType.WRATH) return;

        String typeName = event.getItem().getType().name();
        if (typeName.endsWith("_HELMET") || typeName.endsWith("_CHESTPLATE")
                || typeName.endsWith("_LEGGINGS") || typeName.endsWith("_BOOTS")) {
            if (random.nextBoolean()) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onWrathExpBottle(ExpBottleEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player player)) return;
        if (plugin.getPlayerSin(player) != SinType.WRATH) return;

        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor != null && armor.containsEnchantment(Enchantment.MENDING)
                    && armor.getItemMeta() instanceof Damageable dmg && dmg.hasDamage()) {
                int repair = random.nextInt(31) + 10;
                dmg.setDamage(Math.max(0, dmg.getDamage() - repair));
                armor.setItemMeta(dmg);
                break;
            }
        }
    }

    @EventHandler
    public void onWrathPotionExtend(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (plugin.getPlayerSin(player) != SinType.WRATH) return;
        if (event.getNewEffect() == null) return;

        PotionEffect effect = event.getNewEffect();
        if (effect.getDuration() <= 100) return;

        if (POSITIVE_EFFECTS.contains(effect.getType())) {
            int extendedDuration = (int) (effect.getDuration() * 5.333);
            if (effect.getDuration() != extendedDuration) {
                event.setCancelled(true);
                Bukkit.getScheduler().runTaskLater(plugin, () ->
                        player.addPotionEffect(new PotionEffect(
                                effect.getType(),
                                extendedDuration,
                                effect.getAmplifier(),
                                effect.isAmbient(),
                                effect.hasParticles(),
                                effect.hasIcon()
                        )), 1L);
            }
        }
    }
}
