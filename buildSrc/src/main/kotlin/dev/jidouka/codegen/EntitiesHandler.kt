package dev.jidouka.codegen

import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

public abstract class EntitiesHandler {
    public abstract val enabled: Property<Boolean>
    public abstract val excludedDomains: SetProperty<String>
    public abstract val excludedEntities: SetProperty<String>

    /**
     * Property names to generate for entities in place of the generated ones, by entity ID.
     *
     * Each entity is generated as a property on its domain's entities class, and automations refer to the entity
     * through it: `light.desk_zone` becomes `deskZone` on `LightEntities`. The name is made from the object ID. An entry
     * here replaces it, for example `propertyNameOverrides.put("light.tv_surroundings", "tvSurroundingsMain")`. The
     * entity's class is named from the property, so it follows: `LightState.TvSurroundingsMain`.
     *
     * The build asks for an entry when it can't use the generated name: two entities in a domain would get the same
     * name, the name is reserved (`all`, or a class named `Companion`), or the object ID has no letter or digit. An
     * entry is also how to replace the `_` a name gets when its object ID starts with a digit. The name is used as
     * written, so it has to be a valid Kotlin name.
     */
    public abstract val propertyNameOverrides: MapProperty<String, String>

    /**
     * Excludes every entity whose ID matches [pattern] out of generation.
     *
     * @param pattern An entity ID, where `*` matches any run of characters, for example `device_tracker.alices_*`
     */
    public fun exclude(pattern: String) {
        excludedEntities.add(pattern)
    }
}
