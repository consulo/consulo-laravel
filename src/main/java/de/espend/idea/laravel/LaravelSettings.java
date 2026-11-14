package de.espend.idea.laravel;

import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.module.extension.ModuleExtensionHelper;
import consulo.project.Project;
import consulo.util.jdom.JDOMUtil;
import consulo.util.xml.serializer.SkipDefaultValuesSerializationFilters;
import consulo.util.xml.serializer.XmlSerializer;
import de.espend.idea.laravel.module.extension.LaravelModuleExtension;
import de.espend.idea.laravel.view.dict.TemplatePath;
import org.apache.commons.lang3.StringUtils;
import org.jdom.Element;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Laravel settings of a module, serialized into the Laravel module extension element.
 * <p>
 * Instances returned by {@link #getInstance(Project)} are read-only views: changes must go through
 * the module extension configuration panel so they are committed into the module.
 *
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class LaravelSettings {
    public boolean useAutoPopup = false;
    public @Nullable String routerNamespace;
    public @Nullable String mainLanguage;

    public @Nullable List<TemplatePath> templatePaths = new ArrayList<>();

    /**
     * Settings of the first module (in module manager order) with the Laravel module extension,
     * or a fresh default instance if Laravel is not enabled in the project.
     */
    public static LaravelSettings getInstance(Project project) {
        LaravelModuleExtension extension = findProjectExtension(project);
        return extension != null ? extension.getSettings() : new LaravelSettings();
    }

    /**
     * First module (in module manager order) with an enabled Laravel module extension
     */
    public static @Nullable LaravelModuleExtension findProjectExtension(Project project) {
        if (project.isDisposed() || project.isDefault()) {
            return null;
        }

        Collection<LaravelModuleExtension> extensions = ModuleExtensionHelper.getInstance(project).getModuleExtensions(LaravelModuleExtension.class);
        if (extensions.isEmpty()) {
            return null;
        }

        if (extensions.size() == 1) {
            return extensions.iterator().next();
        }

        // stable order
        for (Module module : ModuleManager.getInstance(project).getModules()) {
            LaravelModuleExtension extension = module.getExtension(LaravelModuleExtension.class);
            if (extension != null) {
                return extension;
            }
        }

        return null;
    }

    public String getMainLanguage() {
        return !StringUtils.isBlank(mainLanguage) ? mainLanguage : "en";
    }

    public Element serialize(String elementName) {
        Element element = new Element(elementName);
        serializeInto(element);
        return element;
    }

    /**
     * Writes all non default values as children of the element
     */
    public void serializeInto(Element element) {
        XmlSerializer.serializeInto(this, element, new SkipDefaultValuesSerializationFilters());
    }

    public static LaravelSettings deserialize(@Nullable Element element) {
        LaravelSettings settings = new LaravelSettings();
        if (element != null) {
            XmlSerializer.deserializeInto(settings, element);
        }
        return settings;
    }

    /**
     * Deep copy, nested setting beans are not shared
     */
    public LaravelSettings copy() {
        return deserialize(serialize("settings"));
    }

    public boolean isSame(LaravelSettings settings) {
        return JDOMUtil.areElementsEqual(serialize("settings"), settings.serialize("settings"));
    }
}
