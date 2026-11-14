/**
 * Laravel plugin.
 *
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
module de.espend.idea.laravel {
    requires consulo.ide.api;
    requires consulo.language.api;
    requires consulo.language.impl;
    requires consulo.language.editor.api;
    requires consulo.language.editor.ui.api;
    requires consulo.language.editor.refactoring.api;
    requires consulo.code.editor.api;
    requires consulo.configurable.api;
    requires consulo.datacontext.api;
    requires consulo.document.api;
    requires consulo.file.editor.api;
    requires consulo.file.chooser.api;
    requires consulo.module.content.api;
    requires consulo.module.api;
    requires consulo.localize.api;
    requires consulo.virtual.file.system.api;
    requires consulo.project.ui.api;
    requires consulo.ui.api;
    requires consulo.ui.ex.api;
    requires consulo.ui.ex.awt.api;
    requires consulo.php.api;
    requires consulo.php;
    requires consulo.blade.api;
    requires consulo.tailwindcss.api;
    requires com.intellij.xml.api;
    requires com.intellij.xml;
    requires org.apache.commons.lang3;
    requires com.google.gson;

    exports de.espend.idea.laravel;
    exports de.espend.idea.laravel.module.extension;

    opens de.espend.idea.laravel.view.dict to com.google.gson, consulo.util.xml.serializer;
    opens de.espend.idea.laravel to consulo.util.xml.serializer;
    opens de.espend.idea.laravel.module.extension to consulo.util.xml.serializer;
}
