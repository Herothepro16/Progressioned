package net.Herothepro.progressioned.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.Herothepro.progressioned.Progressioned;
import net.Herothepro.progressioned.block.ModBlocks;
import net.Herothepro.progressioned.block.custom.PostBlock;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ModdedPostLootProvider implements DataProvider {
    private final PackOutput output;

    public ModdedPostLootProvider(PackOutput output) {
        this.output = output;
    }

    public static String requiredMod(String registryPath) {
        for (ModBlocks.WoodDefinition wood : ModBlocks.WOODS) {
            String modId = wood.modId();
            if (modId.equals(Progressioned.MOD_ID) || modId.equals("minecraft")) {
                continue;
            }
            if (registryPath.startsWith(modId + "_") && registryPath.endsWith("_post")) {
                return modId;
            }
        }
        return null;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Path folder = this.output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(Progressioned.MOD_ID).resolve("loot_table").resolve("blocks");

        List<CompletableFuture<?>> futures = new ArrayList<>();
        for (DeferredHolder<Block, ? extends Block> entry : ModBlocks.BLOCKS.getEntries()) {
            if (!(entry.get() instanceof PostBlock)) {
                continue;
            }
            String path = entry.getId().getPath();
            String modId = requiredMod(path);
            if (modId == null) {
                continue;
            }
            futures.add(DataProvider.saveStable(cache, dropSelfTable(entry.getId(), modId), folder.resolve(path + ".json")));
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    private static JsonObject dropSelfTable(ResourceLocation blockId, String requiredMod) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", requiredMod);
        JsonArray loadConditions = new JsonArray();
        loadConditions.add(condition);

        JsonObject survives = new JsonObject();
        survives.addProperty("condition", "minecraft:survives_explosion");
        JsonArray poolConditions = new JsonArray();
        poolConditions.add(survives);

        JsonObject entryJson = new JsonObject();
        entryJson.addProperty("type", "minecraft:item");
        entryJson.addProperty("name", blockId.toString());
        JsonArray entries = new JsonArray();
        entries.add(entryJson);

        JsonObject pool = new JsonObject();
        pool.addProperty("bonus_rolls", 0.0);
        pool.add("conditions", poolConditions);
        pool.add("entries", entries);
        pool.addProperty("rolls", 1.0);
        JsonArray pools = new JsonArray();
        pools.add(pool);

        JsonObject root = new JsonObject();
        root.add("neoforge:conditions", loadConditions);
        root.addProperty("type", "minecraft:block");
        root.add("pools", pools);
        root.addProperty("random_sequence", Progressioned.MOD_ID + ":blocks/" + blockId.getPath());
        return root;
    }

    @Override
    public String getName() {
        return "Modded post loot tables";
    }
}