package de.espend.idea.laravel.blade.actions;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;
import consulo.annotation.component.ActionRefAnchor;
import consulo.language.Language;
import consulo.localize.LocalizeValue;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.IdeActions;
import consulo.dataContext.DataContext;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.language.psi.PsiElement;
import consulo.language.editor.refactoring.action.RefactoringActionHandler;
import consulo.language.editor.refactoring.action.BaseRefactoringAction;
import com.jetbrains.php.blade.BladeLanguage;
import de.espend.idea.laravel.LaravelProjectComponent;
import org.jspecify.annotations.Nullable;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
@ActionImpl(
    id = "Laravel.ExtractPartialView",
    parents = @ActionParentRef(value = @ActionRef(id = IdeActions.GROUP_REFACTOR), anchor = ActionRefAnchor.FIRST)
)
public class ExtractPartialViewAction extends BaseRefactoringAction {
    public ExtractPartialViewAction() {
        super(LocalizeValue.localizeTODO("Extract partial view"), LocalizeValue.empty());
    }

    @Override
    protected boolean isAvailableInEditorOnly() {
        return true;
    }

    @Override
    protected boolean isEnabledOnElements(PsiElement[] psiElements) {
        return true;
    }

    @Nullable
    @Override
    protected RefactoringActionHandler getHandler(DataContext dataContext) {
        return new ExtractPartialViewHandler();
    }

    @Override
    protected boolean isAvailableForLanguage(Language language) {
        return BladeLanguage.INSTANCE.getID().equals(language.getID());
    }

    @Override
    @RequiredReadAction
    protected void updateInRead(AnActionEvent anActionEvent) {
        super.updateInRead(anActionEvent);

        final Project project = anActionEvent.getData(Project.KEY);
        if (project == null) {
            return;
        }

        if(!LaravelProjectComponent.isEnabled(project)) {
            anActionEvent.getPresentation().setVisible(false);
            return;
        }

        Editor editor = anActionEvent.getData(Editor.KEY);

        if(editor == null) {
            return;
        }

        anActionEvent.getPresentation().setEnabled((editor.getSelectionModel().hasSelection()));
    }
}
