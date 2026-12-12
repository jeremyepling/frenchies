package net.j40climb.frenchies.test;

import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

final class CreateDelightRecipeGameTests {
    static final String PACK_ID = "mod/frenchies:datapacks/create_farmers_delight";
    private static final String DELIGHT = "farmersdelight:integration/create/";

    static void verify(GameTestHelper h) {
        h.assertTrue(h.getLevel().getServer().getPackRepository().getSelectedIds().contains(PACK_ID),
                "The pinned Create and Farmer's Delight recipe overlay was not selected");
        for (var input : List.of("rice_panicle", "wild_beetroots", "wild_cabbages", "wild_carrots",
                "wild_onions", "wild_potatoes", "wild_rice", "wild_tomatoes")) {
            var milling = recipe(h, DELIGHT + "milling/" + input, "create:milling");
            h.assertTrue(milling.getProcessingDuration() == 50
                            && milling.getIngredients().size() == 1
                            && milling.getIngredients().getFirst().test(item("farmersdelight:" + input)),
                    "Milling changed the input or processing time for " + input);
        }
        var onions = recipe(h, DELIGHT + "milling/wild_onions", "create:milling");
        outputs(h, onions, 3);
        output(h, onions, 0, "minecraft:magenta_dye", 1, 1);
        output(h, onions, 1, "minecraft:magenta_dye", 3, 0.2f);
        output(h, onions, 2, "minecraft:lime_dye", 1, 0.1f);
        var rice = recipe(h, DELIGHT + "milling/wild_rice", "create:milling");
        outputs(h, rice, 2);
        output(h, rice, 0, "farmersdelight:rice", 1, 1);
        output(h, rice, 1, "farmersdelight:straw", 1, 0.5f);

        var chocolate = recipe(h, DELIGHT + "filling/chocolate_pie", "create:filling");
        fluidInput(h, chocolate, "create:chocolate", 500);
        outputs(h, chocolate, 1);
        output(h, chocolate, 0, "farmersdelight:chocolate_pie", 1, 1);

        var crust = recipe(h, DELIGHT + "mixing/pie_crust_from_mixing", "create:mixing");
        fluidInput(h, crust, "minecraft:milk", 250);
        h.assertTrue(crust.getIngredients().size() == 3 && crust.getIngredients().stream()
                        .allMatch(ingredient -> ingredient.test(item("create:wheat_flour"))),
                "Pie crust mixing did not retain all three wheat flour inputs");
        outputs(h, crust, 1);
        output(h, crust, 0, "farmersdelight:pie_crust", 1, 1);

        var milk = recipe(h, "create:emptying/compat/farmersdelight/milk_bottle", "create:emptying");
        outputs(h, milk, 1);
        output(h, milk, 0, "minecraft:glass_bottle", 1, 1);
        var fluids = milk.getFluidResults();
        h.assertTrue(fluids.size() == 1 && fluids.getFirst().getAmount() == 250
                        && BuiltInRegistries.FLUID.getKey(fluids.getFirst().getFluid()).equals(Identifier.parse("minecraft:milk")),
                "Emptying the milk bottle did not return 250 mB of milk");

        var haunting = recipe(h, "create:haunting/compat/farmersdelight/rotten_tomato", "create:haunting");
        outputs(h, haunting, 1);
        output(h, haunting, 0, "farmersdelight:rotten_tomato", 1, 1);
        h.succeed();
    }

    private static ProcessingRecipe<?, ?> recipe(GameTestHelper h, String id, String type) {
        var key = ResourceKey.create(Registries.RECIPE, Identifier.parse(id));
        var recipe = h.getLevel().getServer().getRecipeManager().byKey(key);
        h.assertTrue(recipe.isPresent() && recipe.orElseThrow().value() instanceof ProcessingRecipe<?, ?>
                        && BuiltInRegistries.RECIPE_TYPE.getKey(recipe.orElseThrow().value().getType()).equals(Identifier.parse(type)),
                id + " did not load through the expected Create recipe type " + type);
        return (ProcessingRecipe<?, ?>) recipe.orElseThrow().value();
    }

    private static void fluidInput(GameTestHelper h, ProcessingRecipe<?, ?> recipe, String fluid, int amount) {
        var ingredients = recipe.getFluidIngredients();
        var sample = new FluidStack(BuiltInRegistries.FLUID.getOptional(Identifier.parse(fluid)).orElseThrow(), amount);
        h.assertTrue(ingredients.size() == 1 && ingredients.getFirst().amount() == amount && ingredients.getFirst().test(sample),
                "Create did not decode the " + fluid + " ingredient at " + amount + " mB");
    }

    private static void outputs(GameTestHelper h, ProcessingRecipe<?, ?> recipe, int count) {
        h.assertTrue(recipe.getRollableResults().size() == count, "Create changed the number of item output entries");
    }

    private static void output(GameTestHelper h, ProcessingRecipe<?, ?> recipe, int index, String id, int count, float chance) {
        var result = recipe.getRollableResults().get(index);
        h.assertTrue(ItemStack.matches(result.getStack(), item(id).copyWithCount(count)) && result.getChance() == chance,
                "Create changed " + id + " at output " + index + " (expected " + count + " at " + chance + ")");
    }

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow());
    }
}
