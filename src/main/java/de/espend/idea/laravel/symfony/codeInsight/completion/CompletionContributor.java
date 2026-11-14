package de.espend.idea.laravel.symfony.codeInsight.completion;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import de.espend.idea.laravel.LaravelProjectComponent;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionContributor;
import de.espend.idea.laravel.symfony.codeInsight.GotoCompletionProviderInterface;
import de.espend.idea.laravel.symfony.codeInsight.utils.GotoCompletionUtil;

@ExtensionImpl
public class CompletionContributor extends consulo.language.editor.completion.CompletionContributor {

    public CompletionContributor() {
        extend(CompletionType.BASIC, PlatformPatterns.psiElement(), new CompletionProvider() {
            @Override
            public void addCompletions(CompletionParameters completionParameters, ProcessingContext processingContext, CompletionResultSet completionResultSet) {

                PsiElement psiElement = completionParameters.getOriginalPosition();
                if (psiElement == null || !LaravelProjectComponent.isEnabled(psiElement)) {
                    return;
                }

                CompletionContributorParameter parameter = null;

                for(GotoCompletionContributor contributor: GotoCompletionUtil.getContributors(psiElement)) {
                    GotoCompletionProviderInterface formReferenceCompletionContributor = contributor.getProvider(psiElement);
                    if(formReferenceCompletionContributor != null) {
                        completionResultSet.addAllElements(
                            formReferenceCompletionContributor.getLookupElements()
                        );

                        if(parameter == null) {
                            parameter = new CompletionContributorParameter(completionParameters, processingContext, completionResultSet);
                        }

                        formReferenceCompletionContributor.getLookupElements(parameter);
                    }
                }

            }
        });
    }

    @Override
    public Language getLanguage() {
        return Language.ANY;
    }
}
