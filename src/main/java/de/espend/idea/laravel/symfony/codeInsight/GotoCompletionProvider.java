package de.espend.idea.laravel.symfony.codeInsight;

import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.language.psi.PsiElement;
import de.espend.idea.laravel.symfony.codeInsight.completion.CompletionContributorParameter;

import java.util.Collection;
import java.util.Collections;

public abstract class GotoCompletionProvider implements GotoCompletionProviderInterface {

    private final PsiElement element;

    public GotoCompletionProvider(PsiElement element) {
        this.element = element;
    }

    protected Project getProject() {
        return this.element.getProject();
    }

    protected PsiElement getElement() {
        return this.element;
    }

    public Collection<PsiElement> getPsiTargets(PsiElement element) {
        return Collections.emptyList();
    }

    public void getLookupElements(CompletionContributorParameter parameter) {}

    public Collection<? extends PsiElement> getPsiTargets(PsiElement psiElement, int offset, Editor editor) {
        return Collections.emptyList();
    }
}
