package de.espend.idea.laravel.symfony.codeInsight;

import consulo.language.psi.PsiElement;
import org.jspecify.annotations.Nullable;

public interface GotoCompletionContributor {
    @Nullable
    GotoCompletionProvider getProvider(@Nullable PsiElement psiElement);
}
