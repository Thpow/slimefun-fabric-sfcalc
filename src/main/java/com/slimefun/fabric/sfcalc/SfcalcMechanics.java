package com.slimefun.fabric.sfcalc;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.slimefun.fabric.SlimefunItems;
import com.slimefun.fabric.crafting.Ingredient;
import com.slimefun.fabric.crafting.SlimefunRecipes;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** Source-faithful recursive raw-material calculator for {@code /sfcalc}. */
public final class SfcalcMechanics {
    private SfcalcMechanics() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> dispatcher.register(
                Commands.literal("sfcalc").then(Commands.argument("id", StringArgumentType.word())
                        .suggests((c, builder) -> {
                            for (var item : SlimefunItems.all()) builder.suggest(item.id().toLowerCase(Locale.ROOT));
                            return builder.buildFuture();
                        })
                        .executes(c -> execute(c.getSource(), StringArgumentType.getString(c, "id"), 1))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(c -> execute(c.getSource(), StringArgumentType.getString(c, "id"),
                                        IntegerArgumentType.getInteger(c, "amount")))))));
    }

    private static int execute(net.minecraft.commands.CommandSourceStack source, String id, int amount) {
        String finalId = id.toUpperCase(Locale.ROOT);
        if (SlimefunItems.get(finalId) == null) {
            source.sendFailure(Component.literal("Unknown Slimefun item: " + finalId));
            return 0;
        }
        Map<String, Long> result = calculate(finalId, amount);
        source.sendSuccess(() -> Component.literal("Materials for " + amount + "x " + finalId + ":"), false);
        result.entrySet().stream().filter(e -> e.getValue() > 0).sorted(Map.Entry.comparingByKey())
                .forEach(e -> source.sendSuccess(() -> Component.literal("- " + e.getKey() + ": " + e.getValue()), false));
        return 1;
    }

    public static Map<String, Long> calculate(String id, long amount) {
        Map<String, Long> result = new LinkedHashMap<>();
        expand(id.toUpperCase(Locale.ROOT), amount, result, new java.util.HashSet<>());
        return result;
    }

    private static void expand(String id, long amount, Map<String, Long> result, java.util.Set<String> path) {
        if (!path.add(id)) {
            result.merge("sf:" + id, amount, Long::sum);
            return;
        }
        SlimefunRecipes.GridRecipe recipe = SlimefunRecipes.allGrid().stream()
                .filter(r -> id.equals(r.out().sfId())).findFirst().orElse(null);
        if (recipe == null) {
            result.merge("sf:" + id, amount, Long::sum);
        } else {
            long operations = (amount + recipe.out().count() - 1) / recipe.out().count();
            for (Ingredient ingredient : recipe.grid()) {
                if (ingredient == null) continue;
                long needed = operations * ingredient.count();
                if (ingredient.sfId() != null) expand(ingredient.sfId(), needed, result, path);
                else result.merge(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getKey(ingredient.item()).toString(), needed, Long::sum);
            }
        }
        path.remove(id);
    }
}
