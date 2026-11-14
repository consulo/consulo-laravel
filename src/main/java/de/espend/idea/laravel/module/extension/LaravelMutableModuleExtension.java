package de.espend.idea.laravel.module.extension;

import consulo.disposer.Disposable;
import consulo.localize.LocalizeValue;
import consulo.module.content.layer.ModuleRootLayer;
import consulo.module.extension.MutableModuleExtension;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.ScrollableLayout;
import consulo.ui.layout.TabbedLayout;
import de.espend.idea.laravel.LaravelSettings;
import de.espend.idea.laravel.ui.LaravelGeneralSettingsForm;
import de.espend.idea.laravel.ui.TemplateSettingsForm;
import org.jspecify.annotations.Nullable;

/**
 * Editable copy of {@link LaravelModuleExtension}. The configuration panel writes straight into the copied
 * {@link LaravelSettings} bean, which is copied back into the immutable extension on commit.
 */
public class LaravelMutableModuleExtension extends LaravelModuleExtension implements MutableModuleExtension<LaravelModuleExtension> {
    public LaravelMutableModuleExtension(String id, ModuleRootLayer moduleRootLayer) {
        super(id, moduleRootLayer);
    }

    @RequiredUIAccess
    @Override
    public @Nullable Component createConfigurationComponent(Disposable uiDisposable, Runnable updateOnCheck) {
        LaravelSettings settings = getSettings();

        TabbedLayout tabs = TabbedLayout.create();
        tabs.addTab(
            LocalizeValue.localizeTODO("General"),
            ScrollableLayout.create(new LaravelGeneralSettingsForm(settings).createComponent())
        );
        tabs.addTab(
            LocalizeValue.localizeTODO("Views / Templates"),
            new TemplateSettingsForm(getProject(), settings).createComponent(uiDisposable)
        );
        return tabs;
    }

    @Override
    public void setEnabled(boolean enabled) {
        myIsEnabled = enabled;
    }

    @Override
    public boolean isModified(LaravelModuleExtension originalExtension) {
        return myIsEnabled != originalExtension.isEnabled() || !getSettings().isSame(originalExtension.getSettings());
    }
}
