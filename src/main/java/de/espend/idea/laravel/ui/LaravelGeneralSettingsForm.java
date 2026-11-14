package de.espend.idea.laravel.ui;

import consulo.localize.LocalizeValue;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.util.FormBuilder;
import de.espend.idea.laravel.LaravelSettings;
import org.apache.commons.lang3.StringUtils;

/**
 * "General" section of the Laravel module extension panel. Every change is written into the bound {@link LaravelSettings} bean.
 *
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class LaravelGeneralSettingsForm {
    private final LaravelSettings mySettings;

    public LaravelGeneralSettingsForm(LaravelSettings settings) {
        mySettings = settings;
    }

    @RequiredUIAccess
    public Component createComponent() {
        CheckBox useAutoPopup = CheckBox.create(LocalizeValue.localizeTODO("Use auto popup for completion"), mySettings.useAutoPopup);
        useAutoPopup.addValueListener(event -> mySettings.useAutoPopup = Boolean.TRUE.equals(event.getValue()));

        TextBox routerNamespace = TextBox.create(StringUtils.defaultString(mySettings.routerNamespace));
        routerNamespace.addValueListener(event -> mySettings.routerNamespace = StringUtils.defaultIfEmpty(event.getValue(), null));

        TextBox mainLanguage = TextBox.create(mySettings.getMainLanguage());
        mainLanguage.addValueListener(event -> mySettings.mainLanguage = StringUtils.defaultIfEmpty(event.getValue(), null));

        FormBuilder builder = FormBuilder.create();
        builder.addBottom(useAutoPopup);
        builder.addLabeled(LocalizeValue.localizeTODO("Router namespace"), routerNamespace);
        builder.addLabeled(LocalizeValue.localizeTODO("Main language"), mainLanguage);
        return builder.build();
    }
}
