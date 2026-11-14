package de.espend.idea.laravel.symfony.codeInsight;

import consulo.language.pattern.ElementPattern;
import consulo.language.psi.PsiElement;

public interface GotoCompletionRegistrarParameter {
    public void register(ElementPattern<? extends PsiElement> pattern, GotoCompletionContributor contributor);
}
