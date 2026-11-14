package de.espend.idea.laravel.composer;

import consulo.annotation.component.ExtensionImpl;
import consulo.localize.LocalizeValue;
import consulo.php.composer.newProject.ComposerProjectTemplate;
import consulo.ui.image.Image;
import de.espend.idea.laravel.LaravelIcons;

/**
 * A new Laravel application, created from the {@code laravel/laravel} application skeleton
 */
@ExtensionImpl
public class LaravelComposerProjectTemplate implements ComposerProjectTemplate {
    @Override
    public String getId() {
        return "laravel";
    }

    @Override
    public LocalizeValue getName() {
        return LocalizeValue.localizeTODO("Laravel Application");
    }

    @Override
    public Image getIcon() {
        return LaravelIcons.LARAVEL;
    }

    @Override
    public String getPackageName() {
        return "laravel/laravel";
    }

    @Override
    public LocalizeValue getDescription() {
        return LocalizeValue.localizeTODO("A Laravel application (laravel/laravel) with routes, controllers, Blade views, config and translations");
    }
}
