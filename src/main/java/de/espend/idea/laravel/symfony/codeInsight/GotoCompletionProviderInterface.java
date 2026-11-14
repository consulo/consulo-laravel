package de.espend.idea.laravel.symfony.codeInsight;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.codeEditor.Editor;
import consulo.language.psi.PsiElement;
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression;
import de.espend.idea.laravel.symfony.codeInsight.completion.CompletionContributorParameter;

import java.util.Collection;
import java.util.Collections;

public interface GotoCompletionProviderInterface {
    void getLookupElements(CompletionContributorParameter parameter);

    Collection<LookupElement> getLookupElements();

    default Collection<PsiElement> getPsiTargets(StringLiteralExpression element) {
        return Collections.emptyList();
    }

    Collection<PsiElement> getPsiTargets(PsiElement element);

    Collection<? extends PsiElement> getPsiTargets(PsiElement psiElement, int offset, Editor editor);
}
