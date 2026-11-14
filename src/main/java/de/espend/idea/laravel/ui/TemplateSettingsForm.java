package de.espend.idea.laravel.ui;

import consulo.disposer.Disposable;
import consulo.disposer.Disposer;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.Button;
import consulo.ui.Component;
import consulo.ui.Label;
import consulo.ui.Table;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.toolbar.AddAction;
import consulo.ui.ex.toolbar.DownMoveAction;
import consulo.ui.ex.toolbar.EditAction;
import consulo.ui.ex.toolbar.RemoveAction;
import consulo.ui.ex.toolbar.ToolbarDecoratorBuilderFactory;
import consulo.ui.ex.toolbar.UpMoveAction;
import consulo.ui.layout.DockLayout;
import consulo.ui.layout.HorizontalLayout;
import consulo.ui.model.FlatDataModel;
import consulo.ui.model.MutableFlatDataModel;
import de.espend.idea.laravel.LaravelSettings;
import de.espend.idea.laravel.view.ViewCollector;
import de.espend.idea.laravel.view.dict.TemplatePath;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * "Views / Templates" section of the Laravel module extension panel. Every change of the template path table is written
 * into the bound {@link LaravelSettings} bean; loading the table is not a change.
 *
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class TemplateSettingsForm {
    private final Project myProject;
    private final LaravelSettings mySettings;
    private @Nullable MutableFlatDataModel<TemplatePath> myModel;
    private @Nullable Table<TemplatePath> myTable;
    private boolean myLoading = false;

    public TemplateSettingsForm(Project project, LaravelSettings settings) {
        myProject = project;
        mySettings = settings;
    }

    @RequiredUIAccess
    public Component createComponent(Disposable uiDisposable) {
        Disposer.register(uiDisposable, () -> {
            myModel = null;
            myTable = null;
        });

        MutableFlatDataModel<TemplatePath> model = FlatDataModel.of(List.of());
        myModel = model;
        model.addListener(event -> {
            if (!myLoading) {
                writeSettings(model);
            }
        });

        Table<TemplatePath> table = Table.create(model);
        table.addColumn(LocalizeValue.localizeTODO("Namespace"), item -> StringUtils.defaultString(item.getNamespace()));
        table.addColumn(LocalizeValue.localizeTODO("Path"), item -> StringUtils.defaultString(item.getPath()));
        table.addColumn(LocalizeValue.localizeTODO("Parser"), item -> item.isCustomPath() ? "Custom" : "Internal");
        myTable = table;

        Component tablePanel = ToolbarDecoratorBuilderFactory.getInstance()
            .create(table)
            .addOrReplaceAction(new AddAction<>() {
                @RequiredUIAccess
                @Override
                protected void doAdd(AnActionEvent e) {
                    openTemplatePathDialog(null);
                }
            })
            .addOrReplaceAction(new EditAction<>() {
                @RequiredUIAccess
                @Override
                public void updateAtUI(AnActionEvent e) {
                    super.updateAtUI(e);
                    disableForInternalPath(e, getSelectedValue(e));
                }

                @RequiredUIAccess
                @Override
                protected void doEdit(TemplatePath value, AnActionEvent e) {
                    openTemplatePathDialog(value);
                }
            })
            .addOrReplaceAction(new RemoveAction<>() {
                @RequiredUIAccess
                @Override
                public void updateAtUI(AnActionEvent e) {
                    super.updateAtUI(e);
                    disableForInternalPath(e, getSelectedValue(e));
                }

                @RequiredUIAccess
                @Override
                protected void doRemove(TemplatePath value, AnActionEvent e) {
                    model.remove(value);
                }
            })
            .disableAction(UpMoveAction.class)
            .disableAction(DownMoveAction.class)
            .build();

        Button resetToDefault = Button.create(LocalizeValue.localizeTODO("Reset To Default"), event -> reloadTemplatePaths(false));

        HorizontalLayout northPanel = HorizontalLayout.create();
        northPanel.add(Label.create(LocalizeValue.localizeTODO("Manage Blade template paths")));
        northPanel.add(resetToDefault);

        DockLayout root = DockLayout.create();
        root.top(northPanel);
        root.center(tablePanel);

        reloadTemplatePaths(true);

        return root;
    }

    /**
     * @param includeSettings {@code false} drops all custom paths, which is a modification
     */
    @RequiredUIAccess
    private void reloadTemplatePaths(boolean includeSettings) {
        MutableFlatDataModel<TemplatePath> model = myModel;
        if (model == null) {
            return;
        }

        List<TemplatePath> items = new ArrayList<>();
        // internal defaults only, the custom ones come from the edited settings bean
        for (TemplatePath templatePath : ViewCollector.getPaths(myProject, false, false)) {
            items.add(templatePath.clone());
        }

        if (includeSettings && mySettings.templatePaths != null) {
            for (TemplatePath templatePath : mySettings.templatePaths) {
                items.add(templatePath.clone());
            }
        }

        myLoading = true;
        try {
            model.replaceAll(items);
        }
        finally {
            myLoading = false;
        }

        if (!includeSettings) {
            writeSettings(model);
        }
    }

    private static void disableForInternalPath(AnActionEvent e, @Nullable TemplatePath selectedObject) {
        if (selectedObject == null || !selectedObject.isCustomPath()) {
            e.getPresentation().setEnabled(false);
        }
    }

    private void writeSettings(MutableFlatDataModel<TemplatePath> model) {
        List<TemplatePath> templatePaths = new ArrayList<>();
        for (TemplatePath templatePath : model) {
            if (templatePath.isCustomPath()) {
                templatePaths.add(templatePath.clone());
            }
        }

        mySettings.templatePaths = templatePaths;
    }

    @RequiredUIAccess
    private void openTemplatePathDialog(@Nullable TemplatePath templatePath) {
        TemplatePathDialog.show(myProject, templatePath, newTemplatePath -> {
            MutableFlatDataModel<TemplatePath> model = myModel;
            Table<TemplatePath> table = myTable;
            if (model == null || table == null) {
                return;
            }

            if (templatePath != null) {
                int index = model.indexOf(templatePath);
                if (index < 0) {
                    model.add(newTemplatePath);
                }
                else {
                    model.remove(templatePath);
                    model.add(newTemplatePath, index);
                }
            }
            else {
                model.add(newTemplatePath);
            }
            table.select(newTemplatePath);
        });
    }
}
