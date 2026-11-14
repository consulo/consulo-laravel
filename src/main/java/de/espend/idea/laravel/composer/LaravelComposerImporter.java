package de.espend.idea.laravel.composer;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.module.Module;
import consulo.module.content.layer.ModifiableRootModel;
import consulo.php.composer.importer.ComposerImporter;
import consulo.php.composer.importer.ComposerPackage;
import consulo.tailwindcss.module.extension.TailwindMutableModuleExtension;
import consulo.virtualFileSystem.VirtualFile;
import de.espend.idea.laravel.module.extension.LaravelMutableModuleExtension;

import java.io.IOException;

/**
 * Enables the Laravel module extension when a Composer project requiring Laravel is imported or created, and the
 * Tailwind CSS one when its {@code package.json} requires Tailwind CSS
 */
@ExtensionImpl
public class LaravelComposerImporter implements ComposerImporter {
    @Override
    public boolean isApplicable(ComposerPackage composerPackage) {
        return composerPackage.requires("laravel/framework");
    }

    @RequiredReadAction
    @Override
    public void process(Module module, ModifiableRootModel model, ComposerPackage composerPackage, VirtualFile packageRoot) {
        LaravelMutableModuleExtension extension = model.getExtensionWithoutCheck(LaravelMutableModuleExtension.class);
        if (extension != null) {
            extension.setEnabled(true);
        }
        // a Laravel application ships Tailwind CSS since Laravel 11
        if (usesTailwind(packageRoot)) {
            TailwindMutableModuleExtension tailwind = model.getExtensionWithoutCheck(TailwindMutableModuleExtension.class);
            if (tailwind != null) {
                tailwind.setEnabled(true);
            }
        }
    }

    /**
     * Whether the {@code package.json} next to {@code composer.json} requires Tailwind CSS
     */
    private static boolean usesTailwind(VirtualFile packageRoot) {
        VirtualFile packageJson = packageRoot.findChild("package.json");
        if (packageJson == null) {
            return false;
        }
        try {
            return new String(packageJson.contentsToByteArray(), packageJson.getCharset()).contains("\"tailwindcss\"");
        }
        catch (IOException e) {
            return false;
        }
    }
}
