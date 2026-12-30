package dev.caos.caosmod.client;

import dev.caos.caosmod.mixin.ModelPartAccessor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;

/** Descobre bracos e pernas de qualquer modelo. Bracos primeiro, direito antes do esquerdo. */
public class Limbs {
    /** parts = o membro e camadas sobre ele (manga, calca); chain = pais ate chegar nele. */
    public record Limb(String name, List<ModelPart> parts, List<ModelPart> chain) {}

    private static final Map<EntityModel<?>, List<Limb>> CACHE = new WeakHashMap<>();

    private static boolean isLimb(String name) {
        return (name.contains("arm") && !name.contains("armor")) || name.contains("leg");
    }

    private static void walk(ModelPart part, List<ModelPart> chain, List<Limb> out) {
        ((ModelPartAccessor) (Object) part).caos$children().forEach((key, child) -> {
            String name = key.toLowerCase(Locale.ROOT);
            if (isLimb(name)) {
                out.add(new Limb(name, List.of(child), List.copyOf(chain)));
            } else {
                chain.add(child);
                walk(child, chain, out);
                chain.remove(chain.size() - 1);
            }
        });
    }

    /** 0/1 bracos, 2/3 pernas. Nos quadrupedes as patas da frente fazem de bracos. */
    public static Limb slot(EntityModel<?> model, int which) {
        String side = which % 2 == 0 ? "right" : "left";
        for (String wanted : which < 2 ? new String[] {"arm", "front"} : new String[] {"hind", "leg"}) {
            for (Limb limb : of(model)) {
                String name = limb.name();
                if (name.contains(side) && name.contains(wanted) && !(which >= 2 && name.contains("front"))) return limb;
            }
        }
        return null;
    }

    public static List<Limb> of(EntityModel<?> model) {
        return CACHE.computeIfAbsent(model, Limbs::find);
    }

    private static List<Limb> find(EntityModel<?> model) {
        List<Limb> out = new ArrayList<>();
        if (model instanceof HierarchicalModel<?> tree) {
            walk(tree.root(), new ArrayList<>(), out);
        } else {
            Map<String, ModelPart> named = new LinkedHashMap<>();
            for (Class<?> type = model.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || field.getType() != ModelPart.class) continue;
                    try {
                        field.setAccessible(true);
                        ModelPart part = (ModelPart) field.get(model);
                        if (part != null) named.put(field.getName().toLowerCase(Locale.ROOT), part);
                    } catch (Exception ignored) {
                    }
                }
            }
            named.forEach((name, part) -> {
                if (!isLimb(name)) return;
                List<ModelPart> parts = new ArrayList<>(List.of(part));
                String side = name.startsWith("right") ? "right" : "left";
                ModelPart layer = named.get(side + (name.contains("arm") ? "sleeve" : "pants"));
                if (layer != null) parts.add(layer);
                out.add(new Limb(name, parts, List.of()));
            });
        }
        out.sort(Comparator.<Limb>comparingInt(l -> l.name().contains("arm") ? 0 : 1)
                .thenComparingInt(l -> l.name().contains("right") ? 0 : 1)
                .thenComparing(Limb::name));
        return out;
    }
}
