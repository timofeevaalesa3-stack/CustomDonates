package ru.betterranks;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.ProjectileHitEvent;\nimport org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import java.util.*;

public final class BetterRanks extends JavaPlugin implements Listener, CommandExecutor {
    private final Map<UUID, Long> balances = new HashMap<>();\n    private final Map<UUID, Integer> launchedBalls = new HashMap<>();
    private NamespacedKey ballKey;
    private static final String[] BALLS = {"Шар Мертвых","Шар Бесконечности","Шар Грома","Шар Теней","Шар Хаоса","Шар Феникса","Шар Ледяного Сердца","Шар Пустоты"};
    private static final long[] PRICES = {3750,6250,5000,4375,8750,10000,7500,12500};
    private static final String[] RANKS = {"REDSTONE","LAZULI","COAL","DIAMOND","EMERALD","GOLD","IRON","VIP+","VIP"};
    private static final double[] RANK_WEIGHTS = {1.5,3,7.1,13,20,29,35,40,55};

    @Override public void onEnable() {
        ballKey = new NamespacedKey(this,"magic_ball");
        saveDefaultConfig();
        if (!getConfig().isConfigurationSection("balances")) getConfig().createSection("balances");
        for (String id : getConfig().getConfigurationSection("balances").getKeys(false)) {
            try { balances.put(UUID.fromString(id), getConfig().getLong("balances."+id)); }
            catch (IllegalArgumentException ex) { getLogger().warning("Invalid UUID in balances: " + id); }
        }
        for (String name : List.of("rubles","bal","pay","eco","shop","brcase")) {
            PluginCommand command = getCommand(name);
            if (command != null) command.setExecutor(this);
            else getLogger().severe("Missing command in plugin.yml: " + name);
        }
        getServer().getPluginManager().registerEvents(this,this);
        getLogger().info("BETTER RANKS enabled");
    }

    @Override public void onDisable() { saveBalances(); }

    private void saveBalances() {
        for (var entry : balances.entrySet()) getConfig().set("balances."+entry.getKey(),entry.getValue());
        saveConfig();
    }
    private long bal(OfflinePlayer player) { return balances.getOrDefault(player.getUniqueId(),0L); }
    private void set(OfflinePlayer player,long value) { balances.put(player.getUniqueId(),Math.max(0,value)); }
    private void msg(CommandSender sender,String message) { sender.sendMessage(ChatColor.LIGHT_PURPLE+"[BETTER RANKS] "+ChatColor.GRAY+message); }
    private boolean validAmount(String[] args,int index) {
        try { return Long.parseLong(args[index]) >= 0; } catch (Exception ex) { return false; }
    }

    @EventHandler public void join(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPlayedBefore()) {
            player.setPlayerListName(ChatColor.GRAY+"[PLAYER] "+player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"lp user "+player.getName()+" parent set PLAYER");\n            msg(player,"Тебе автоматически выдана привилегия PLAYER. Баланс: "+bal(player)+" ₽.");
        }
    }

    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);

        if (cmd.equals("bal")) {
            if (args.length == 0 && sender instanceof Player player) msg(sender,"Баланс: "+bal(player)+" ₽");
            else if (args.length > 0) {
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
                msg(sender,"Баланс "+(target.getName() == null ? args[0] : target.getName())+": "+bal(target)+" ₽");
            } else msg(sender,"Использование: /bal [игрок]");
            return true;
        }

        if (cmd.equals("pay")) {
            if (!(sender instanceof Player player) || args.length != 2 || !validAmount(args,1)) {
                msg(sender,"Использование: /pay игрок сумма"); return true;
            }
            Player target = Bukkit.getPlayerExact(args[0]);
            long amount = Long.parseLong(args[1]);
            if (target == null || target.equals(player) || amount < 1 || bal(player) < amount) {
                msg(sender,"Игрок не найден, сумма неверна или недостаточно рублей."); return true;
            }
            set(player,bal(player)-amount);
            set(target,bal(target)+amount);
            msg(player,"Переведено "+amount+" ₽ игроку "+target.getName());
            msg(target,"Получено "+amount+" ₽ от "+player.getName());
            return true;
        }

        if (cmd.equals("eco") || (cmd.equals("rubles") && args.length > 0)) {
            if (!sender.hasPermission("betterranks.admin")) { msg(sender,"Нет прав."); return true; }
            if (args.length != 3 || !List.of("give","take","set").contains(args[0].toLowerCase(Locale.ROOT)) || !validAmount(args,2)) {
                msg(sender,"Использование: /rubles give|take|set игрок сумма"); return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            long amount = Long.parseLong(args[2]);
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "give" -> set(target,bal(target)+amount);
                case "take" -> set(target,bal(target)-amount);
                case "set" -> set(target,amount);
                default -> { msg(sender,"Неизвестная операция."); return true; }
            }
            saveBalances();
            msg(sender,"Баланс "+(target.getName() == null ? args[1] : target.getName())+": "+bal(target)+" ₽");
            return true;
        }

        if (cmd.equals("rubles")) {
            if (sender instanceof Player player) msg(sender,"Твой баланс: "+bal(player)+" ₽");
            else msg(sender,"Использование: /rubles give|take|set игрок сумма");
            return true;
        }

        if (!(sender instanceof Player player)) { msg(sender,"Команда доступна игроку."); return true; }
        if (cmd.equals("shop")) { openShop(player); return true; }
        if (cmd.equals("brcase")) { openCases(player); return true; }
        return true;
    }

    private ItemStack item(Material material,String name,String lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE+name);
        meta.setLore(List.of(ChatColor.GRAY+lore));
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack ball(int index) {
        ItemStack stack = item(Material.SNOWBALL,BALLS[index],"Цена: "+PRICES[index]+" ₽ | Уникальный магический предмет");
        ItemMeta meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(ballKey,PersistentDataType.INTEGER,index);
        stack.setItemMeta(meta);
        return stack;
    }

    private void openShop(Player player) {
        Inventory inventory = Bukkit.createInventory(null,27,ChatColor.DARK_PURPLE+"BETTER RANKS | Магические шары");
        for (int index=0; index<8; index++) inventory.setItem(10+index,ball(index));
        player.openInventory(inventory);
    }

    private void openCases(Player player) {
        Inventory inventory = Bukkit.createInventory(null,27,ChatColor.DARK_PURPLE+"BETTER RANKS | Кейсы");
        inventory.setItem(11,item(Material.GOLD_INGOT,"Рублёвый кейс","Цена: 500 ₽"));
        inventory.setItem(13,item(Material.CHEST,"Кейс наборов","Цена: 750 ₽"));
        inventory.setItem(15,item(Material.NETHER_STAR,"Донат-кейс","Цена: 1500 ₽"));
        player.openInventory(inventory);
    }

    @EventHandler public void click(org.bukkit.event.inventory.InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = ChatColor.stripColor(event.getView().getTitle());
        if (title == null || !title.startsWith("BETTER RANKS")) return;
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        if (title.contains("Магические шары")) {
            Integer index = clicked.getItemMeta().getPersistentDataContainer().get(ballKey,PersistentDataType.INTEGER);
            if (index == null || index < 0 || index >= BALLS.length) return;
            if (bal(player) < PRICES[index]) { msg(player,"Недостаточно рублей."); return; }
            set(player,bal(player)-PRICES[index]);
            Map<Integer,ItemStack> leftovers = player.getInventory().addItem(ball(index));
            leftovers.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(),item));
            msg(player,"Куплен предмет: "+BALLS[index]);
            saveBalances();
            return;
        }

        int slot = event.getRawSlot();
        long price = slot == 11 ? 500 : slot == 13 ? 750 : slot == 15 ? 1500 : 0;
        if (price == 0 || event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (bal(player) < price) { msg(player,"Недостаточно рублей."); return; }
        set(player,bal(player)-price);

        if (slot == 11) {
            long[] prizes = {100,150,200,300,500,1000,2500};
            int[] weights = {35,25,18,12,6,3,1};
            int pick = new Random().nextInt(Arrays.stream(weights).sum()), index = 0;
            while (pick >= weights[index]) pick -= weights[index++];
            set(player,bal(player)+prizes[index]);
            msg(player,"Из кейса выпало "+prizes[index]+" ₽!");
        } else if (slot == 13) {
            String[] kits = {"PLAYER","VIP","VIP+","IRON","GOLD"};
            String kit = kits[new Random().nextInt(kits.length)];
            boolean dispatched = Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"kit "+kit+" "+player.getName());\n            msg(player,dispatched ? "Получен набор "+kit+"!" : "Выпал набор "+kit+". Проверь, что набор настроен в EssentialsX.");
        } else {
            double total = Arrays.stream(RANK_WEIGHTS).sum();
            double roll = new Random().nextDouble()*total;
            int index = 0;
            while (index < RANK_WEIGHTS.length-1 && roll >= RANK_WEIGHTS[index]) roll -= RANK_WEIGHTS[index++];
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"lp user "+player.getName()+" parent set "+RANKS[index]);\n            msg(player,"Выпала привилегия "+RANKS[index]+"!");
        }
        saveBalances();
    }

    @EventHandler public void launch(ProjectileLaunchEvent event) {\n        if (!(event.getEntity() instanceof Snowball snowball) || !(snowball.getShooter() instanceof Player player)) return;\n        Integer index = readBall(player.getInventory().getItemInMainHand());\n        if (index == null) index = readBall(player.getInventory().getItemInOffHand());\n        if (index != null) launchedBalls.put(snowball.getUniqueId(),index);\n    }\n\n    @EventHandler public void hit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Snowball snowball) || !(snowball.getShooter() instanceof Player player)) return;
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off = player.getInventory().getItemInOffHand();
        Integer index = readBall(main);
        if (index == null) index = readBall(off);
        if (index == null) return;

        Location location = snowball.getLocation();
        World world = location.getWorld();
        if (world == null) return;
        switch (index) {
            case 0 -> {
                world.spawnParticle(Particle.SOUL,location,45,.8,.8,.8,.08);
                for (Entity entity : world.getNearbyEntities(location,4,4,4))
                    if (entity instanceof LivingEntity living && !entity.equals(player))
                        living.addPotionEffect(new PotionEffect(PotionEffectType.WITHER,100,1));
            }
            case 1 -> {
                world.spawnParticle(Particle.END_ROD,location,60,1,1,1,.1);
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION,160,1));
            }
            case 2 -> {
                world.strikeLightningEffect(location);
                for (Entity entity : world.getNearbyEntities(location,3,3,3))
                    if (entity instanceof LivingEntity living && !entity.equals(player)) living.damage(5,player);
            }
            case 3 -> {
                world.spawnParticle(Particle.SMOKE,location,60,1,1,1,.05);
                for (Entity entity : world.getNearbyEntities(location,4,3,4))
                    if (entity instanceof LivingEntity living && !entity.equals(player))
                        living.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS,100,0));
            }
            case 4 -> {
                world.spawnParticle(Particle.EXPLOSION,location,1);
                for (Entity entity : world.getNearbyEntities(location,3,3,3))
                    if (entity instanceof LivingEntity living && !entity.equals(player)) living.damage(7,player);
            }
            case 5 -> {
                world.spawnParticle(Particle.FLAME,location,70,1,1,1,.08);
                player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE,300,0));
            }
            case 6 -> {
                world.spawnParticle(Particle.SNOWFLAKE,location,70,1,1,1,.08);
                for (Entity entity : world.getNearbyEntities(location,4,4,4))
                    if (entity instanceof LivingEntity living && !entity.equals(player))
                        living.addPotionEffect(new PotionEffect(PotionEffectType.SLOW,100,3));
            }
            case 7 -> {
                world.spawnParticle(Particle.PORTAL,location,80,1,1,1,.2);
                for (Entity entity : world.getNearbyEntities(location,3,3,3))
                    if (entity instanceof LivingEntity living && !entity.equals(player)) living.teleport(location);
            }
            default -> { }
        }
    }

    private Integer readBall(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        return stack.getItemMeta().getPersistentDataContainer().get(ballKey,PersistentDataType.INTEGER);
    }
}
