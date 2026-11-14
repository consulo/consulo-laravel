package de.espend.idea.laravel.module.extension;

import consulo.annotation.component.ExtensionImpl;
import consulo.localize.LocalizeValue;
import consulo.module.content.layer.ModuleExtensionProvider;
import consulo.module.content.layer.ModuleRootLayer;
import consulo.module.extension.ModuleExtension;
import consulo.module.extension.MutableModuleExtension;
import consulo.ui.image.Image;
import de.espend.idea.laravel.LaravelIcons;
import org.jspecify.annotations.Nullable;

/**
 * Enables Laravel support for a PHP module
 */
@ExtensionImpl
public class LaravelModuleExtensionProvider implements ModuleExtensionProvider<LaravelModuleExtension> {
    public static final String ID = "laravel";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public @Nullable String getParentId() {
        return "php";
    }

    @Override
    public LocalizeValue getName() {
        return LocalizeValue.localizeTODO("Laravel");
    }

    @Override
    public Image getIcon() {
        return LaravelIcons.LARAVEL;
    }

    @Override
    public ModuleExtension<LaravelModuleExtension> createImmutableExtension(ModuleRootLayer layer) {
        return new LaravelModuleExtension(getId(), layer);
    }

    @Override
    public MutableModuleExtension<LaravelModuleExtension> createMutableExtension(ModuleRootLayer layer) {
        return new LaravelMutableModuleExtension(getId(), layer);
    }
}
