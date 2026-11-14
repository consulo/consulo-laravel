package de.espend.idea.laravel.blade.dict;

import consulo.language.psi.PsiElement;
import consulo.language.ast.IElementType;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class DirectiveParameterVisitorParameter {

    private final PsiElement psiElement;
    private final String content;
    private final IElementType elementType;

    public DirectiveParameterVisitorParameter(PsiElement psiElement, String content, IElementType elementType) {

        this.psiElement = psiElement;
        this.content = content;
        this.elementType = elementType;
    }

    public PsiElement getPsiElement() {
        return psiElement;
    }

    public String getContent() {
        return content;
    }

    public IElementType getElementType() {
        return elementType;
    }

}
