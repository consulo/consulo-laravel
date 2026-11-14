package de.espend.idea.laravel.ui;

import consulo.disposer.Disposable;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.fileChooser.FileChooserTextBoxBuilder;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.Component;
import consulo.ui.TextBox;
import consulo.ui.UIAccess;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.TextComponentAccessor;
import consulo.ui.ex.dialog.DialogDescriptor;
import consulo.ui.ex.dialog.DialogService;
import consulo.ui.util.FormBuilder;
import consulo.util.io.FileUtil;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import de.espend.idea.laravel.view.dict.TemplatePath;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Add / edit dialog of a custom template path
 *
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class TemplatePathDialog extends DialogDescriptor {
    private final Project myProject;
    private final @Nullable TemplatePath myTemplatePath;

    private final TextBox myName = TextBox.create();
    private @Nullable TextBox myNamespacePath;

    @RequiredUIAccess
    private TemplatePathDialog(Project project, @Nullable TemplatePath templatePath) {
        super(LocalizeValue.localizeTODO("Blade Namespace"));
        myProject = project;
        myTemplatePath = templatePath;
    }

    @RequiredUIAccess
    @Override
    public Component createCenterComponent(Disposable uiDisposable) {
        TextBox namespacePath = FileChooserTextBoxBuilder.create(myProject)
            .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFolderDescriptor())
            .textBoxAccessor(new ProjectRelativePathAccessor(myProject))
            .disableCompletion()
            .uiDisposable(uiDisposable)
            .build()
            .getComponent();
        myNamespacePath = namespacePath;

        if (myTemplatePath != null) {
            myName.setValue(StringUtils.defaultString(myTemplatePath.getNamespace()));
            namespacePath.setValue(StringUtils.defaultString(myTemplatePath.getPath()));
        }

        namespacePath.addValueListener(event -> updateOkButtonState());

        FormBuilder builder = FormBuilder.create();
        builder.addLabeled(LocalizeValue.localizeTODO("Namespace"), myName);
        builder.addLabeled(LocalizeValue.localizeTODO("Path"), namespacePath);

        updateOkButtonState();
        return builder.build();
    }

    @RequiredUIAccess
    @Override
    public Component getPreferredFocusedComponent() {
        return myName;
    }

    private String getNamespacePath() {
        TextBox namespacePath = myNamespacePath;
        return namespacePath != null ? StringUtils.defaultString(namespacePath.getValue()) : "";
    }

    @Override
    public boolean doUpdateOkButtonState() {
        return !getNamespacePath().isEmpty();
    }

    @RequiredUIAccess
    private TemplatePath createTemplatePath() {
        return new TemplatePath(getNamespacePath(), StringUtils.defaultIfEmpty(myName.getValue(), null), true);
    }

    /**
     * @param templatePath {@code null} to create a new path
     * @param onOk receives the new template path with the dialog values
     */
    @RequiredUIAccess
    public static void show(Project project, @Nullable TemplatePath templatePath, Consumer<TemplatePath> onOk) {
        TemplatePathDialog descriptor = new TemplatePathDialog(project, templatePath);

        UIAccess uiAccess = UIAccess.current();
        project.getApplication().getInstance(DialogService.class)
            .build(project, descriptor)
            .showAsync()
            .whenCompleteAsync((value, error) -> {
                if (error == null && value != null && !descriptor.getNamespacePath().isEmpty()) {
                    onOk.accept(descriptor.createTemplatePath());
                }
            }, uiAccess);
    }

    /**
     * The chooser starts at the project relative path of the box and writes the chosen path back
     * relative to the project directory (absolute when outside of it)
     */
    private static class ProjectRelativePathAccessor implements TextComponentAccessor<TextBox> {
        private final Project myProject;

        private ProjectRelativePathAccessor(Project project) {
            myProject = project;
        }

        @RequiredUIAccess
        @Override
        public String getValue(TextBox textBox) {
            String text = StringUtils.defaultString(textBox.getValue());

            VirtualFile projectDirectory = myProject.getBaseDir();
            if (projectDirectory == null) {
                return text;
            }

            VirtualFile relativeFile = text.isEmpty() ? null : VirtualFileUtil.findRelativeFile(text, projectDirectory);
            return relativeFile != null ? relativeFile.getPath() : projectDirectory.getPath();
        }

        @RequiredUIAccess
        @Override
        public void setValue(TextBox textBox, String text, boolean fireListeners) {
            String path = FileUtil.toSystemIndependentName(text);

            VirtualFile projectDirectory = myProject.getBaseDir();
            if (projectDirectory != null) {
                String basePath = projectDirectory.getPath();
                if (path.equals(basePath)) {
                    path = "";
                }
                else if (path.startsWith(basePath + "/")) {
                    path = path.substring(basePath.length() + 1);
                }
            }

            textBox.setValue(path, fireListeners);
        }
    }
}
