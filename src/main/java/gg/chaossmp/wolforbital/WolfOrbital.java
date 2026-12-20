package gg.chaossmp.wolforbital;

import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

public final class WolfOrbital extends JavaPlugin implements Listener {

    private NamespacedKey orbitalRodKey;

    private static final int WOLF_COUNT = 25;
    private static final int EFFECT_DURATION_TICKS = 20 * 60 * 30;

    @Override
    public void onEnable() {
        orbitalRodKey = new NamespacedKey(this, "orbital_rod");
        getServer().getPluginManager().registerEvents(this, this);

        if (getCommand("wolforbital") != null) {
            getCommand("wolforbital").setExecutor((sender, command, label, args) -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Команда доступна только игроку.");
                    return true;
                }

                if (!player.hasPermission("wolforbital.use")) {
                    player.sendMessage(color("&cУ вас нет прав."));
                    return true;
                }

                giveOrbitalRod(player);
                return true;
            });
        }

        getLogger().info("WolfOrbital включён.");
    }

    private void giveOrbitalRod(Player player) {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();

        if (meta == null) {
            return;
        }

        meta.setDisplayName(color("&6&lОРБИТАЛЬНАЯ УДОЧКА"));

        List<String> lore = new ArrayList<>();
        lore.add(color("&7Сломайте удочку, чтобы"));
        lore.add(color("&7призвать 25 орбитальных волков."));
        lore.add(color("&cПрочность: 1"));
        meta.setLore(lore);

        if (meta instanceof Damageable damageable) {
            damageable.setDamage(rod.getType().getMaxDurability() - 1);
        }

        meta.getPersistentDataContainer().set(
                orbitalRodKey,
                PersistentDataType.BYTE,
                (byte) 1
        );

        rod.setItemMeta(meta);
        player.getInventory().addItem(rod).values()
                .forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));

        player.sendMessage(color("&8[&6WolfOrbital&8] &aВы получили орбитальную удочку!"));
    }

    @EventHandler
    public void onRodBreak(PlayerItemBreakEvent event) {
        ItemStack brokenItem = event.getBrokenItem();

        if (brokenItem.getType() != Material.FISHING_ROD) {
            return;
        }

        ItemMeta meta = brokenItem.getItemMeta();
        if (meta == null) {
            return;
        }

        Byte marker = meta.getPersistentDataContainer().get(
                orbitalRodKey,
                PersistentDataType.BYTE
        );

        if (marker == null || marker != (byte) 1) {
            return;
        }

        summonWolves(event.getPlayer());
    }

    private void summonWolves(Player player) {
        World world = player.getWorld();
        Location center = player.getLocation();
        int spawned = 0;

        for (int i = 0; i < WOLF_COUNT; i++) {
            double angle = 2.0 * Math.PI * i / WOLF_COUNT;
            double radius = 3.5;

            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;

            Location spawnLocation = center.clone().add(x, 0, z);
            int highestY = world.getHighestBlockYAt(
                    spawnLocation.getBlockX(),
                    spawnLocation.getBlockZ()
            );
            spawnLocation.setY(highestY + 1);

            Wolf wolf = world.spawn(spawnLocation, Wolf.class);
            wolf.setAdult();
            wolf.setTamed(true);
            wolf.setOwner(player);
            wolf.setCollarColor(DyeColor.RED);
            wolf.setCustomName(color("&6Орбитальный волк"));
            wolf.setCustomNameVisible(false);
            wolf.setPersistent(true);
            wolf.setRemoveWhenFarAway(false);

            if (wolf.getAttribute(Attribute.MAX_HEALTH) != null) {
                wolf.getAttribute(Attribute.MAX_HEALTH).setBaseValue(40.0);
            }
            wolf.setHealth(40.0);

            // В 1.21.11 броня волка устанавливается в слот BODY через EntityEquipment.
            ItemStack wolfArmor = new ItemStack(Material.WOLF_ARMOR);
            wolf.getEquipment().setItem(EquipmentSlot.BODY, wolfArmor);

            wolf.addPotionEffect(new PotionEffect(
                    PotionEffectType.STRENGTH,
                    EFFECT_DURATION_TICKS,
                    1,
                    false,
                    true,
                    true
            ));

            wolf.addPotionEffect(new PotionEffect(
                    PotionEffectType.SPEED,
                    EFFECT_DURATION_TICKS,
                    1,
                    false,
                    true,
                    true
            ));

            wolf.addPotionEffect(new PotionEffect(
                    PotionEffectType.FIRE_RESISTANCE,
                    EFFECT_DURATION_TICKS,
                    0,
                    false,
                    true,
                    true
            ));

            spawned++;
        }

        player.sendMessage(color("&8[&6WolfOrbital&8] &aПризвано волков: &f" + spawned));
        player.sendMessage(color("&7Орбитальные волки готовы защищать вас."));
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
