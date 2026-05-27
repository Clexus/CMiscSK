package cn.clexus.cMisc.modules;

import cn.clexus.mythicMobsAddon.MythicMobsAddon;
import cn.clexus.mythicMobsAddon.events.EntityTrueDamageEvent;
import io.lumine.mythic.lib.api.event.AttackUnregisteredEvent;
import io.lumine.mythic.lib.damage.DamageMetadata;
import io.lumine.mythic.lib.damage.DamagePacket;
import io.lumine.mythic.lib.damage.DamageType;
import io.lumine.mythic.lib.damage.indicator.DamageIndicator;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.util.Vector;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class DamageDisplay implements Listener {
    private static final long DISPLAY_LIFETIME_TICKS = 20L;
    private static final long FLASH_LIFETIME_TICKS = 2L;
    private static final Component SHARED_DAMAGE_ICON = DamageDisplay.prefix("💥", NamedTextColor.YELLOW, false);
    private static final Component SHARED_DAMAGE_ICON_CRIT = DamageDisplay.prefix("💥", NamedTextColor.YELLOW, true);
    private static final Map<UUID, DamageDisplayState> ACTIVE_DAMAGE_DISPLAYS = new HashMap<>();
    private static final List<DamageLineType> DAMAGE_LINE_ORDER = List.of(
            DamageLineType.TRUE_DAMAGE,
            DamageLineType.WEAPON,
            DamageLineType.SKILL,
            DamageLineType.PROJECTILE,
            DamageLineType.PHYSICAL,
            DamageLineType.MAGIC,
            DamageLineType.UNARMED,
            DamageLineType.OTHER
    );

    public static final class DamageDisplayState {
        private final TextDisplay display;
        private final List<DamageLine> lines = new ArrayList<>();
        private ScheduledTask removeTask;
        private ScheduledTask flashResetTask;

        private DamageDisplayState(TextDisplay display) {
            this.display = display;
        }
    }

    private static final class DamageLine {
        private final EnumSet<DamageLineType> types = EnumSet.noneOf(DamageLineType.class);
        private double amount;
        private boolean crit;

        private DamageLine(double amount, boolean crit) {
            this.amount = amount;
            this.crit = crit;
        }

        private DamageLine addType(DamageLineType type) {
            this.types.add(type);
            return this;
        }

        private boolean sameTypes(EnumSet<DamageLineType> other) {
            return types.equals(other);
        }

        private void merge(double amount, boolean crit) {
            this.amount += amount;
            this.crit |= crit;
        }

        private Component prefix() {
            Component result = Component.empty();
            for (DamageLineType type : DAMAGE_LINE_ORDER) {
                if (types.contains(type)) {
                    result = result.append(type.prefix(crit));
                }
            }
            return result;
        }

        private NamedTextColor valueColor() {
            for (DamageLineType type : DAMAGE_LINE_ORDER) {
                if (types.contains(type)) {
                    return type.valueColor();
                }
            }
            return NamedTextColor.WHITE;
        }
    }

    private enum DamageLineType {
        TRUE_DAMAGE(DamageDisplay.prefix("☠", NamedTextColor.DARK_GRAY, false), DamageDisplay.prefix("☠", NamedTextColor.DARK_GRAY, false), NamedTextColor.DARK_RED),
        WEAPON(DamageDisplay.prefix("🗡", NamedTextColor.RED, false), DamageDisplay.prefix("🗡", NamedTextColor.RED, true), NamedTextColor.WHITE),
        SKILL(DamageDisplay.prefix("☄", NamedTextColor.GOLD, false), DamageDisplay.prefix("☄", NamedTextColor.GOLD, true), NamedTextColor.WHITE),
        PROJECTILE(DamageDisplay.prefix("➶", NamedTextColor.GREEN, false), DamageDisplay.prefix("➶", NamedTextColor.GREEN, true), NamedTextColor.WHITE),
        PHYSICAL(DamageDisplay.prefix("✘", NamedTextColor.DARK_RED, false), DamageDisplay.prefix("✘", NamedTextColor.DARK_RED, true), NamedTextColor.WHITE),
        MAGIC(DamageDisplay.prefix("✩", NamedTextColor.BLUE, false), DamageDisplay.prefix("✩", NamedTextColor.BLUE, true), NamedTextColor.WHITE),
        UNARMED(DamageDisplay.prefix("🥊", NamedTextColor.AQUA, false), DamageDisplay.prefix("🥊", NamedTextColor.AQUA, true), NamedTextColor.WHITE),
        OTHER(SHARED_DAMAGE_ICON, SHARED_DAMAGE_ICON_CRIT, NamedTextColor.WHITE);

        private final Component normalPrefix;
        private final Component critPrefix;
        private final NamedTextColor valueColor;

        DamageLineType(Component normalPrefix, Component critPrefix, NamedTextColor valueColor) {
            this.normalPrefix = normalPrefix;
            this.critPrefix = critPrefix;
            this.valueColor = valueColor;
        }

        private Component prefix(boolean crit) {
            return crit ? critPrefix : normalPrefix;
        }

        private static DamageLineType from(DamageType damageType) {
            if (damageType == null) {
                return OTHER;
            }

            return switch (damageType) {
                case WEAPON -> WEAPON;
                case SKILL -> SKILL;
                case PROJECTILE -> PROJECTILE;
                case PHYSICAL -> PHYSICAL;
                case MAGIC -> MAGIC;
                case UNARMED -> UNARMED;
                default -> OTHER;
            };
        }

        private NamedTextColor valueColor() {
            return valueColor;
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onTrueDamage(EntityTrueDamageEvent event) {
        if (event.getEntity() instanceof LivingEntity target) {
            updateDamageLine(target, event.getDamage());
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onDamage(AttackUnregisteredEvent event) {
        LivingEntity target = event.getEntity();
        applyMythicDamage(target, event.getDamage());
    }

    private static void applyMythicDamage(LivingEntity target, DamageMetadata damage) {
        DamageDisplayState state = getOrCreateState(target);
        for (DamagePacket packet : damage.getPackets()) {
            double amount = packet.getFinalValue();
            if (amount <= 0D) {
                continue;
            }
            boolean crit = damage.isCrit(new DamageIndicator(amount, packet.getTypes(), packet.getElement()));
            DamageLine line = new DamageLine(amount, crit);
            for (DamageType damageType : packet.getTypes()) {
                DamageLineType lineType = DamageLineType.from(damageType);
                line.addType(lineType);
            }
            if (line.types.isEmpty()) {
                line.addType(DamageLineType.OTHER);
            }
            mergeOrAddLine(state, line);
        }

        refreshDisplay(target, state);
    }

    private static void updateDamageLine(LivingEntity target, double amount) {
        if (amount <= 0D) {
            return;
        }
        DamageDisplayState state = getOrCreateState(target);
        mergeOrAddLine(state, new DamageLine(amount, false).addType(DamageLineType.TRUE_DAMAGE));
        refreshDisplay(target, state);
    }

    private static void mergeOrAddLine(DamageDisplayState state, DamageLine line) {
        for (DamageLine current : state.lines) {
            if (current.sameTypes(line.types)) {
                current.merge(line.amount, line.crit);
                return;
            }
        }
        state.lines.add(line);
    }

    private static DamageDisplayState getOrCreateState(LivingEntity target) {
        UUID targetId = target.getUniqueId();
        DamageDisplayState state = ACTIVE_DAMAGE_DISPLAYS.get(targetId);
        if (state != null && state.display.isValid()) {
            return state;
        }

        cleanupDisplay(targetId);
        TextDisplay display = target.getWorld().spawn(target.getEyeLocation(), TextDisplay.class, d -> {
            d.setTeleportDuration(2);
            d.setInterpolationDelay(2);
            d.setBillboard(Display.Billboard.VERTICAL);
            d.text(Component.empty());
            d.setPersistent(false);
        });
        var loc = target.getEyeLocation().add(randomDirection());
        loc.setPitch(0);
        loc.setYaw(0);
        display.teleport(loc);

        DamageDisplayState newState = new DamageDisplayState(display);
        ACTIVE_DAMAGE_DISPLAYS.put(targetId, newState);
        return newState;
    }

    private static void refreshDisplay(LivingEntity target, DamageDisplayState state) {
        UUID targetId = target.getUniqueId();
        if (!state.display.isValid()) {
            cleanupDisplay(targetId);
            return;
        }

        state.display.text(buildDisplayComponent(state));
        triggerBackgroundFlash(target, targetId, state);
        resetRemoveTask(target, targetId, state);
        if (state.display.getLocation().distanceSquared(target.getEyeLocation()) > 4D) {
            state.display.teleport(target.getEyeLocation().add(randomDirection()));
        }
    }

    private static void triggerBackgroundFlash(LivingEntity target, UUID targetId, DamageDisplayState state) {
        if (state.flashResetTask != null) {
            state.flashResetTask.cancel();
        }
        if (!state.display.isValid()) {
            return;
        }
        state.display.setBackgroundColor(Color.RED);
        state.flashResetTask = target.getScheduler().runDelayed(
                MythicMobsAddon.plugin,
                task -> {
                    DamageDisplayState current = ACTIVE_DAMAGE_DISPLAYS.get(targetId);
                    if (current != state || !state.display.isValid()) {
                        return;
                    }
                    state.display.setBackgroundColor(Color.fromARGB(0x40000000));
                },
                () -> cleanupDisplay(targetId),
                FLASH_LIFETIME_TICKS
        );
    }

    private static void resetRemoveTask(LivingEntity target, UUID targetId, DamageDisplayState state) {
        if (state.removeTask != null) {
            state.removeTask.cancel();
        }
        state.removeTask = target.getScheduler().runDelayed(
                MythicMobsAddon.plugin,
                task -> {
                    DamageDisplayState current = ACTIVE_DAMAGE_DISPLAYS.get(targetId);
                    if (current != state) {
                        return;
                    }
                    cleanupDisplay(targetId);
                },
                () -> cleanupDisplay(targetId),
                DISPLAY_LIFETIME_TICKS
        );
    }

    private static void cleanupDisplay(UUID targetId) {
        DamageDisplayState removed = ACTIVE_DAMAGE_DISPLAYS.remove(targetId);
        if (removed == null) {
            return;
        }
        if (removed.removeTask != null) {
            removed.removeTask.cancel();
        }
        if (removed.flashResetTask != null) {
            removed.flashResetTask.cancel();
        }
        if (removed.display.isValid()) {
            removed.display.remove();
        }
    }

    private static Component buildDisplayComponent(DamageDisplayState state) {
        Component result = Component.empty();
        boolean first = true;

        for (DamageLine line : state.lines) {
            if (line == null || line.amount <= 0D) {
                continue;
            }

            if (!first) {
                result = result.append(Component.text("\n"));
            }
            first = false;
            result = result.append(line.prefix()).append(formatDamageText(line.amount, line.valueColor()));
        }

        return result;
    }

    private static Component formatDamageText(double damage, NamedTextColor color) {
        String value = BigDecimal.valueOf(damage)
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
        return Component.text(value).color(color);
    }

    private static Component prefix(String icon, NamedTextColor color, boolean bold) {
        Component component = Component.text(icon).color(color);
        return bold ? component.decorate(TextDecoration.BOLD) : component;
    }

    private static Vector randomDirection() {
        Vector vector = new Vector(0, 0, 0);
        while (vector.length() == 0) {
            double x = ThreadLocalRandom.current().nextDouble(-1, 1);
            double y = ThreadLocalRandom.current().nextDouble(0, 1);
            double z = ThreadLocalRandom.current().nextDouble(-1, 1);
            vector = new Vector(x, y, z);
        }
        return vector.normalize();
    }
}
