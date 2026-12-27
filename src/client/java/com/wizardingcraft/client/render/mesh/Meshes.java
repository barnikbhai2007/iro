package com.wizardingcraft.client.render.mesh;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.render.mesh.MeshPart.Surface;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads every shape in assets/wizardingcraft/geometry. A resource pack may replace them. */
public final class Meshes implements SimpleSynchronousResourceReloadListener {
    private static final String FOLDER = "geometry";
    private static final String ENDING = ".json";
    private static final float UNIT = 1.0F / 16.0F;

    private static Map<String, Mesh> loaded = Map.of();

    /** @param name file name without its ending, such as {@code low_gate} */
    public static Mesh get(String name) {
        Mesh mesh = loaded.get(name);
        if (mesh == null) {
            throw new IllegalArgumentException("There is no shape called " + name);
        }
        return mesh;
    }

    @Override
    public Identifier getFabricId() {
        return WizardingCraft.id(FOLDER);
    }

    @Override
    public void reload(ResourceManager manager) {
        Map<String, Mesh> meshes = new HashMap<>();
        manager.findResources(FOLDER, id -> id.getNamespace().equals(WizardingCraft.MOD_ID) && id.getPath().endsWith(ENDING)).forEach((id, file) -> {
            String name = id.getPath().substring(FOLDER.length() + 1, id.getPath().length() - ENDING.length());
            try (Reader reader = file.getReader()) {
                meshes.put(name, new Mesh(WizardingCraft.id("textures/entity/" + name + ".png"), part(JsonHelper.deserialize(reader))));
            } catch (IOException | RuntimeException e) {
                WizardingCraft.LOGGER.error("Could not read the shape {}", id, e);
            }
        });
        loaded = Map.copyOf(meshes);
    }

    private static MeshPart part(JsonObject json) {
        Map<Surface, float[]> faces = new EnumMap<>(Surface.class);
        read(json, "quads", Surface.SOLID, faces);
        read(json, "glow", Surface.GLOW, faces);
        read(json, "glass", Surface.GLASS, faces);
        List<MeshPart> children = new ArrayList<>();
        for (JsonElement child : JsonHelper.getArray(json, "children", new JsonArray())) {
            children.add(part(child.getAsJsonObject()));
        }
        JsonArray pivot = JsonHelper.getArray(json, "pivot");
        return new MeshPart(JsonHelper.getString(json, "name"),
                new Vector3f(pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat()), faces, List.copyOf(children));
    }

    private static void read(JsonObject json, String key, Surface surface, Map<Surface, float[]> faces) {
        if (!json.has(key)) {
            return;
        }
        JsonArray quads = JsonHelper.getArray(json, key);
        float[] numbers = new float[quads.size() * MeshPart.QUAD];
        int at = 0;
        for (JsonElement quad : quads) {
            JsonArray row = quad.getAsJsonArray();
            if (row.size() != MeshPart.QUAD) {
                throw new IllegalArgumentException("A face has " + row.size() + " numbers instead of " + MeshPart.QUAD);
            }
            for (int i = 0; i < MeshPart.QUAD; i++) {
                boolean position = i >= 3 && (i - 3) % MeshPart.CORNER < 3;
                numbers[at++] = row.get(i).getAsFloat() * (position ? UNIT : 1.0F);
            }
        }
        faces.put(surface, numbers);
    }
}
