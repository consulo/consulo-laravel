package de.espend.idea.laravel.module.extension;

import consulo.annotation.access.RequiredReadAction;
import consulo.module.content.layer.ModuleRootLayer;
import consulo.module.content.layer.extension.ModuleExtensionBase;
import de.espend.idea.laravel.LaravelSettings;
import org.jdom.Element;

/**
 * Laravel support of a module. The {@link LaravelSettings} bean is serialized into the extension element, skipping default values.
 */
public class LaravelModuleExtension extends ModuleExtensionBase<LaravelModuleExtension> {
    protected volatile LaravelSettings mySettings = new LaravelSettings();

    public LaravelModuleExtension(String id, ModuleRootLayer moduleRootLayer) {
        super(id, moduleRootLayer);
    }

    /**
     * Read-only for the immutable extension; change it through the module extension configuration panel
     */
    public LaravelSettings getSettings() {
        return mySettings;
    }

    @RequiredReadAction
    @Override
    public void commit(LaravelModuleExtension mutableModuleExtension) {
        super.commit(mutableModuleExtension);

        mySettings = mutableModuleExtension.getSettings().copy();
    }

    @Override
    protected void getStateImpl(Element element) {
        mySettings.serializeInto(element);
    }

    @RequiredReadAction
    @Override
    protected void loadStateImpl(Element element) {
        mySettings = LaravelSettings.deserialize(element);
    }
}
