package snaypertihcreator.mineralslimes.client.appearance;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import org.slf4j.Logger;
import software.bernie.geckolib.cache.object.*;

import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public final class DiskModelCache {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path CACHE_DIR = Path.of(".cache", "mineralslimes", "stitched_models");

    private DiskModelCache() {}

    @SuppressWarnings("resource")
    public static void saveModelAsync(BakedGeoModel model, String modelName) {
        if (model == null || modelName == null || modelName.isBlank())
            return;

        Util.ioPool().execute(() -> {
            try { saveModelDirect(model, modelName); } catch (Exception e) {
                LOGGER.error("Failed to write stitched geo model [{}] to disk cache", modelName, e);
            }
        });
    }

    public static void saveModelDirect(BakedGeoModel model, String modelName) throws IOException {
        if (model == null || modelName == null || modelName.isBlank())
            return;

        if (!Files.exists(CACHE_DIR))
            Files.createDirectories(CACHE_DIR);

        String fileName = modelName.endsWith(".geo.json") ? modelName : modelName + ".geo.json";
        Path filePath = CACHE_DIR.resolve(fileName);

        int[] texDimensions = getTextureDimensions(model);
        int texWidth = texDimensions[0];
        int texHeight = texDimensions[1];

        JsonObject root = new JsonObject();
        root.addProperty("format_version", "1.12.0");

        JsonArray geometryArray = new JsonArray();
        JsonObject geometry = new JsonObject();

        JsonObject description = new JsonObject();
        description.addProperty("identifier", "geometry.mineral_slime." + sanitizeIdentifier(modelName));
        description.addProperty("texture_width", texWidth);
        description.addProperty("texture_height", texHeight);
        description.addProperty("visible_bounds_width", 3.0);
        description.addProperty("visible_bounds_height", 3.0);

        JsonArray visibleBoundsOffset = new JsonArray();
        visibleBoundsOffset.add(0.0);
        visibleBoundsOffset.add(0.75);
        visibleBoundsOffset.add(0.0);
        description.add("visible_bounds_offset", visibleBoundsOffset);

        geometry.add("description", description);

        List<GeoBone> allBones = new ArrayList<>();
        for (GeoBone rootBone : model.topLevelBones())
            collectBonesRecursively(rootBone, allBones);

        JsonArray bonesArray = new JsonArray();
        for (GeoBone bone : allBones)
            bonesArray.add(serializeBone(bone, texWidth, texHeight));

        geometry.add("bones", bonesArray);

        geometryArray.add(geometry);
        root.add("minecraft:geometry", geometryArray);

        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            GSON.toJson(root, writer);
        }

        LOGGER.info("Exported runtime stitched geo model to: {}", filePath.toAbsolutePath());
    }

    private static void collectBonesRecursively(GeoBone bone, List<GeoBone> outBones) {
        if (bone == null) return;
        outBones.add(bone);
        for (GeoBone child : bone.getChildBones())
            collectBonesRecursively(child, outBones);
    }

    private static @NotNull JsonObject serializeBone(@NotNull GeoBone bone, int texWidth, int texHeight) {
        JsonObject boneJson = new JsonObject();
        boneJson.addProperty("name", bone.getName());

        if (bone.getParent() != null)
            boneJson.addProperty("parent", bone.getParent().getName());

        JsonArray pivotArray = new JsonArray();
        pivotArray.add(roundToTwoDecimals(bone.getPivotX()));
        pivotArray.add(roundToTwoDecimals(bone.getPivotY()));
        pivotArray.add(roundToTwoDecimals(bone.getPivotZ()));
        boneJson.add("pivot", pivotArray);

        float rotXDeg = (float) -Math.toDegrees(bone.getRotX());
        float rotYDeg = (float) -Math.toDegrees(bone.getRotY());
        float rotZDeg = (float) Math.toDegrees(bone.getRotZ());

        if (Math.abs(rotXDeg) > 0.001f || Math.abs(rotYDeg) > 0.001f || Math.abs(rotZDeg) > 0.001f) {
            JsonArray rotArray = new JsonArray();
            rotArray.add(roundToTwoDecimals(rotXDeg));
            rotArray.add(roundToTwoDecimals(rotYDeg));
            rotArray.add(roundToTwoDecimals(rotZDeg));
            boneJson.add("rotation", rotArray);
        }

        if (Boolean.TRUE.equals(bone.shouldNeverRender())) boneJson.addProperty("neverRender", true);

        if (bone.getMirror() != null && bone.getMirror()) boneJson.addProperty("mirror", true);

        if (bone.getInflate() != null && bone.getInflate() != 0.0)
            boneJson.addProperty("inflate", roundToTwoDecimals(bone.getInflate()));

        if (bone.getCubes() != null && !bone.getCubes().isEmpty()) {
            JsonArray cubesArray = new JsonArray();
            for (GeoCube cube : bone.getCubes())
                if (cube != null) cubesArray.add(serializeCube(cube, texWidth, texHeight));
            boneJson.add("cubes", cubesArray);
        }
        return boneJson;
    }

    private static @NotNull JsonObject serializeCube(GeoCube cube, int texWidth, int texHeight) {
        JsonObject cubeJson = new JsonObject();

        double[] origin = calculateCubeOrigin(cube);
        JsonArray originArray = new JsonArray();
        originArray.add(origin[0]);
        originArray.add(origin[1]);
        originArray.add(origin[2]);
        cubeJson.add("origin", originArray);

        JsonArray sizeArray = new JsonArray();
        Vec3 size = cube.size() != null ? cube.size() : Vec3.ZERO;
        sizeArray.add(roundToTwoDecimals(size.x));
        sizeArray.add(roundToTwoDecimals(size.y));
        sizeArray.add(roundToTwoDecimals(size.z));
        cubeJson.add("size", sizeArray);

        Vec3 pivot = cube.pivot() != null ? cube.pivot() : Vec3.ZERO;
        JsonArray pivotArray = new JsonArray();
        pivotArray.add(roundToTwoDecimals(pivot.x));
        pivotArray.add(roundToTwoDecimals(pivot.y));
        pivotArray.add(roundToTwoDecimals(pivot.z));
        cubeJson.add("pivot", pivotArray);

        Vec3 rot = cube.rotation() != null ? cube.rotation() : Vec3.ZERO;
        if (Math.abs(rot.x) > 0.001 || Math.abs(rot.y) > 0.001 || Math.abs(rot.z) > 0.001) {
            JsonArray rotArray = new JsonArray();
            rotArray.add(roundToTwoDecimals(rot.x));
            rotArray.add(roundToTwoDecimals(rot.y));
            rotArray.add(roundToTwoDecimals(rot.z));
            cubeJson.add("rotation", rotArray);
        }

        if (cube.inflate() != 0.0) {
            cubeJson.addProperty("inflate", roundToTwoDecimals(cube.inflate()));
        }

        if (cube.mirror()) {
            cubeJson.addProperty("mirror", true);
        }

        JsonObject uvObj = serializeCubeUV(cube, texWidth, texHeight);
        if (!uvObj.keySet().isEmpty()) {
            cubeJson.add("uv", uvObj);
        }

        return cubeJson;
    }

    @Contract("_ -> new")
    private static double @NotNull [] calculateCubeOrigin(@NotNull GeoCube cube) {
        if (cube.quads() == null || cube.quads().length == 0) {
            return new double[]{0.0, 0.0, 0.0};
        }

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;

        int vertexCount = 0;
        for (GeoQuad quad : cube.quads()) {
            if (quad == null || quad.vertices() == null) continue;
            for (GeoVertex vertex : quad.vertices()) {
                if (vertex == null || vertex.position() == null) continue;
                Vector3f pos = vertex.position();
                if (pos.x() < minX) minX = pos.x();
                if (pos.y() < minY) minY = pos.y();
                if (pos.z() < minZ) minZ = pos.z();
                if (pos.x() > maxX) maxX = pos.x();
                vertexCount++;
            }
        }

        if (vertexCount == 0) {
            return new double[]{0.0, 0.0, 0.0};
        }

        double inflate = cube.inflate();
        double sizeX = cube.size() != null ? cube.size().x : 0;

        float measuredWidth = maxX - minX;
        boolean isDividedBy16 = (sizeX > 0 && Math.abs(measuredWidth * 16.0f - (sizeX + 2.0 * inflate)) < 0.15f);

        double originX;
        double originY;
        double originZ;

        if (isDividedBy16) {
            originX = (minX * 16.0) + inflate;
            originY = (minY * 16.0) + inflate;
            originZ = (minZ * 16.0) + inflate;
        } else {
            originX = minX + inflate;
            originY = minY + inflate;
            originZ = minZ + inflate;
        }

        return new double[]{
                roundToTwoDecimals(originX),
                roundToTwoDecimals(originY),
                roundToTwoDecimals(originZ)
        };
    }

    private static JsonObject serializeCubeUV(GeoCube cube, int texWidth, int texHeight) {
        JsonObject uvObj = new JsonObject();
        if (cube.quads() == null) {
            return uvObj;
        }

        for (GeoQuad quad : cube.quads()) {
            if (quad == null || quad.direction() == null) continue;
            String faceName = quad.direction().getName().toLowerCase();

            float minU = Float.POSITIVE_INFINITY;
            float minV = Float.POSITIVE_INFINITY;
            float maxU = Float.NEGATIVE_INFINITY;
            float maxV = Float.NEGATIVE_INFINITY;

            if (quad.vertices() != null) {
                for (GeoVertex v : quad.vertices()) {
                    if (v == null) continue;
                    if (v.texU() < minU) minU = v.texU();
                    if (v.texV() < minV) minV = v.texV();
                    if (v.texU() > maxU) maxU = v.texU();
                    if (v.texV() > maxV) maxV = v.texV();
                }
            }

            if (minU != Float.POSITIVE_INFINITY && maxU != Float.NEGATIVE_INFINITY) {
                JsonObject faceJson = new JsonObject();

                JsonArray uvArr = new JsonArray();
                uvArr.add(roundToTwoDecimals(minU * texWidth));
                uvArr.add(roundToTwoDecimals(minV * texHeight));
                faceJson.add("uv", uvArr);

                JsonArray uvSizeArr = new JsonArray();
                uvSizeArr.add(roundToTwoDecimals((maxU - minU) * texWidth));
                uvSizeArr.add(roundToTwoDecimals((maxV - minV) * texHeight));
                faceJson.add("uv_size", uvSizeArr);

                uvObj.add(faceName, faceJson);
            }
        }

        return uvObj;
    }

    private static int[] getTextureDimensions(BakedGeoModel model) {
        int width = 64;
        int height = 64;

        if (model != null && model.properties() != null) {
            Object props = model.properties();
            try {
                Method wMethod = props.getClass().getMethod("textureWidth");
                Object wVal = wMethod.invoke(props);
                if (wVal instanceof Number num) {
                    width = num.intValue();
                }
            } catch (Throwable ignored) {}

            try {
                Method hMethod = props.getClass().getMethod("textureHeight");
                Object hVal = hMethod.invoke(props);
                if (hVal instanceof Number num) {
                    height = num.intValue();
                }
            } catch (Throwable ignored) {}
        }

        return new int[]{width > 0 ? width : 64, height > 0 ? height : 64};
    }

    private static double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static @NotNull String sanitizeIdentifier(@NotNull String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9_.-]", "_");
    }
}