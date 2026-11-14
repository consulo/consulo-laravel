package de.espend.idea.laravel.config;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.Language;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.psi.PsiElement;
import com.jetbrains.php.PhpIndex;
import com.jetbrains.php.lang.PhpLanguage;
import com.jetbrains.php.lang.parser.PhpElementTypes;
import com.jetbrains.php.lang.psi.elements.*;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionLanguageRegistrar;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionProvider;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionRegistrarParameter;
import de.espend.idea.laravel.symfony.codeInsight.utils.PhpElementsUtil;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.stream.Collectors;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class ProviderGotoCompletion implements GotoCompletionLanguageRegistrar {

    @Override
    public void register(GotoCompletionRegistrarParameter registrar) {
        registrar.register(PlatformPatterns.psiElement(), psiElement -> {
            if(psiElement == null || !psiElement.getContainingFile().getName().contains("app.php")) {
                return null;
            }

            // array('providers' => array('foo'))
            PsiElement literal = psiElement.getParent();
            if(literal instanceof StringLiteralExpression) {
                PsiElement arrayValue = literal.getParent();
                if(arrayValue.getNode().getElementType() == PhpElementTypes.ARRAY_VALUE) {
                    PsiElement arrayCreation = arrayValue.getParent();
                    if(arrayCreation instanceof ArrayCreationExpression) {
                        PsiElement arrayValueKey = arrayCreation.getParent();
                        if(arrayValueKey.getNode().getElementType() == PhpElementTypes.ARRAY_VALUE) {
                            PsiElement hashArrayElement = arrayValueKey.getParent();
                            if(hashArrayElement instanceof ArrayHashElement) {
                                PhpPsiElement key = ((ArrayHashElement) hashArrayElement).getKey();
                                if(key instanceof StringLiteralExpression && "providers".equals(((StringLiteralExpression) key).getContents())) {
                                    return new ProviderName(psiElement);
                                }

                            }
                        }
                    }
                }
            }

            return null;
        });

    }

    @Override
    public boolean support(Language language) {
        return PhpLanguage.INSTANCE == language;
    }

    private class ProviderName extends GotoCompletionProvider {

        public ProviderName(PsiElement element) {
            super(element);
        }

        @Override
        public Collection<LookupElement> getLookupElements() {

            return PhpIndex.getInstance(getProject()).getAllSubclasses("\\Illuminate\\Support\\ServiceProvider")
                .stream()
                .map(phpClass -> LookupElementBuilder.create(phpClass.getPresentableFQN())
                    .withIcon(phpClass.getIcon())).collect(Collectors.toCollection(ArrayList::new)
                );
        }

        @Override
        public Collection<PsiElement> getPsiTargets(StringLiteralExpression element) {

            String contents = element.getContents();
            if(StringUtils.isBlank(contents)) {
                return Collections.emptyList();
            }

            Collection<PsiElement> psiElements = new ArrayList<>();
            for(PhpClass phpClass: PhpElementsUtil.getClassesOrInterfaces(element.getProject(), contents)) {
                psiElements.add(phpClass);
            }

            return psiElements;
        }
    }
}
