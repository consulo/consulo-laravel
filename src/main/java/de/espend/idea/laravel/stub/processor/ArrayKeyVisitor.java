package de.espend.idea.laravel.stub.processor;

import consulo.language.psi.PsiElement;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public interface ArrayKeyVisitor {
    void visit(String key, PsiElement psiKey, boolean isRootElement);
}
